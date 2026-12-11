package com.zifeng.immersiveprospecting;

import blusunrize.immersiveengineering.api.excavator.ExcavatorHandler;
import blusunrize.immersiveengineering.api.excavator.MineralMix;
import blusunrize.immersiveengineering.api.excavator.MineralVein;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * 矿脉扫描仪。
 *
 * 按住右键蓄力（望远镜视角 + 环绕粒子 + 提示音）后松开，服务端读取该维度真实的
 * {@link MineralVein}（中心 + 半径 + 储量）和一张低分辨率地形图，一起发给客户端。
 *
 * 地形只采样当前已加载的区块（用 getChunkNow，不阻塞加载），所以只有玩家探索过的范围
 * 会有地形底图，其余是深色底——避免一次扫描把上千个区块同步加载进来卡死主线程。
 */
public class VeinScannerItem extends Item {
    /** 蓄力时长（tick），40 = 2 秒 */
    public static final int SCAN_TICKS = 40;
    /** 默认扫描半径（方块） */
    public static final int RANGE = 512;
    /** 单次最多回传的矿脉数量，防止极端存档把包撑爆 */
    public static final int MAX_VEINS = 2048;

    /** 底图像素边长；512 像素铺满 473px 的地图区，接近 1:1，地形细节不会被平均掉 */
    public static final int MAP_PIXELS = 512;
    /** 每个像素覆盖的方块数，512 × 2 = 1024 格，正好覆盖扫描半径 */
    public static final int MAP_SCALE = 2;

    public VeinScannerItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip,
                                net.minecraft.world.item.TooltipFlag flag) {
        tooltip.add(Component.translatable("item.immersiveprospecting.vein_scanner.desc")
                .withStyle(ChatFormatting.GRAY));
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        // 用格挡姿势而不是望远镜：望远镜会把物品抬到眼前，反而看不见手持动画
        return UseAnim.BLOCK;
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return SCAN_TICKS;
    }

    @Override
    public boolean isEnchantable(ItemStack stack) {
        return false;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        if (level.isClientSide) {
            level.playLocalSound(player.getX(), player.getY(), player.getZ(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.35f, 1.9f, false);
        }
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    /** 蓄力期间的手部/世界动画：环绕玩家上升的青色粒子 + 节拍提示音 */
    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remainingUseDuration) {
        if (!level.isClientSide) {
            return;
        }
        int elapsed = SCAN_TICKS - remainingUseDuration;
        if (elapsed <= 0) {
            return;
        }

        if (elapsed % 2 == 0) {
            double angle = elapsed * 0.45;
            double radius = 0.8 + (elapsed / (double) SCAN_TICKS) * 1.9;
            double px = entity.getX() + Math.cos(angle) * radius;
            double pz = entity.getZ() + Math.sin(angle) * radius;
            double py = entity.getY() + 0.35 + (elapsed % 12) * 0.07;
            level.addParticle(ParticleTypes.END_ROD, px, py, pz, 0.0, 0.015, 0.0);
            if (elapsed % 4 == 0) {
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, px, py, pz, 0.0, 0.05, 0.0);
            }
        }

        if (elapsed % 10 == 1) {
            level.playLocalSound(entity.getX(), entity.getY(), entity.getZ(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.45f,
                    1.2f + elapsed / (float) SCAN_TICKS, false);
        }
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
        if (!level.isClientSide && entity instanceof ServerPlayer serverPlayer) {
            scan(serverPlayer);
            level.playSound(null, serverPlayer.blockPosition(), SoundEvents.BEACON_ACTIVATE,
                    SoundSource.PLAYERS, 0.45f, 1.6f);
        }
        return stack;
    }

    /** 服务端扫描并把结果发给玩家 */
    public static void scan(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        BlockPos origin = player.blockPosition();

        // 扫描半径跟随服务端视距（和地图一样按玩家视距走），限制在 64–512 格
        int range = Math.max(64, Math.min(512, player.server.getPlayerList().getViewDistance() * 16));
        int mapScale = Math.max(1, (int) Math.ceil(range * 2.0 / MAP_PIXELS));

        Collection<MineralVein> all;
        try {
            all = ExcavatorHandler.getMineralVeinList().get(level.dimension());
        } catch (Exception e) {
            all = List.of();
        }

        List<VeinEntry> entries = new ArrayList<>();
        for (MineralVein vein : all) {
            ColumnPos center = vein.getPos();
            double dist = Math.hypot(center.x() - (double) origin.getX(), center.z() - (double) origin.getZ());
            if (dist > range + vein.getRadius()) {
                continue;
            }
            entries.add(new VeinEntry(
                    vein.getMineralName().toString(),
                    center.x(),
                    center.z(),
                    vein.getRadius(),
                    vein.getDepletion(),
                    weightOf(level, vein)
            ));
        }

        entries.sort(Comparator.comparingDouble(e -> e.distanceTo(origin.getX(), origin.getZ())));
        if (entries.size() > MAX_VEINS) {
            entries = new ArrayList<>(entries.subList(0, MAX_VEINS));
        }

        byte[] rawMap = sampleMapColors(level, origin.getX(), origin.getZ(), mapScale);
        byte[] packedMap = ProspectResponsePayload.compress(rawMap);
        boolean compressed = packedMap.length < rawMap.length;
        boolean canTeleport = player.hasPermissions(2);

        PacketDistributor.sendToPlayer(player, new ProspectResponsePayload(
                List.copyOf(entries), origin.getX(), origin.getZ(), range,
                canTeleport, MAP_PIXELS, mapScale, compressed, packedMap));
    }

    /** 矿脉权重；配方缺失时返回 -1 */
    private static int weightOf(Level level, MineralVein vein) {
        try {
            MineralMix mix = vein.getMineral(level);
            if (mix != null) {
                return mix.weight;
            }
        } catch (Exception ignored) {
        }
        return -1;
    }

    // ------------------------------------------------------------------ 原版地图式底图采样

    /**
     * 按原版 {@code MapItem.update} 的算法采样底图：
     * 每个像素遍历 {@link #MAP_SCALE}×{@link #MAP_SCALE} 方块，取每列顶层非空气方块的 {@code MapColor}，
     * 统计出现次数取众数；再用相邻像素的高度差（水面改用水深）算 4 级明暗。
     *
     * 只采样已加载区块（{@code getChunkNow}，不阻塞加载），未加载像素写 0，客户端显示为底色。
     */
    private static byte[] sampleMapColors(ServerLevel level, int centerX, int centerZ, int scale) {
        int pixels = MAP_PIXELS;
        int half = pixels / 2 * scale;
        int minY = level.getMinBuildHeight();
        byte[] out = new byte[pixels * pixels];
        int[] colorCounts = new int[64];
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        Heightmap.Types heightmap = Heightmap.Types.WORLD_SURFACE;

        for (int px = 0; px < pixels; px++) {
            // 原版也是每列重置上一像素高度
            double previousHeight = 0.0;
            for (int py = 0; py < pixels; py++) {
                int wx = centerX - half + px * scale;
                int wz = centerZ - half + py * scale;
                int index = py * pixels + px;

                LevelChunk chunk = level.getChunkSource().getChunkNow(wx >> 4, wz >> 4);
                if (chunk == null) {
                    out[index] = 0;
                    previousHeight = 0.0;
                    continue;
                }

                java.util.Arrays.fill(colorCounts, 0);
                int depthSum = 0;
                double heightSum = 0.0;

                for (int ox = 0; ox < scale; ox++) {
                    for (int oz = 0; oz < scale; oz++) {
                        int x = wx + ox;
                        int z = wz + oz;
                        int y = chunk.getHeight(heightmap, x & 15, z & 15) + 1;
                        BlockState state;
                        if (y <= minY + 1) {
                            state = Blocks.BEDROCK.defaultBlockState();
                            y = minY + 1;
                        } else {
                            do {
                                pos.set(x, --y, z);
                                state = chunk.getBlockState(pos);
                            } while (state.getMapColor(level, pos) == MapColor.NONE && y > minY);
                        }

                        // 水下：统计水深，颜色按水算（与原版 getCorrectStateForFluidBlock 等效）
                        int fluidDepth = 0;
                        if (y > minY && !state.getFluidState().isEmpty()) {
                            int below = y - 1;
                            BlockState belowState;
                            pos.set(x, below, z);
                            do {
                                pos.setY(below--);
                                belowState = chunk.getBlockState(pos);
                                fluidDepth++;
                            } while (below > minY && !belowState.getFluidState().isEmpty());
                            state = Blocks.WATER.defaultBlockState();
                        }

                        depthSum += fluidDepth;
                        heightSum += (double) y / (scale * scale);
                        MapColor mapColor = state.getMapColor(level, pos);
                        colorCounts[mapColor.id]++;
                    }
                }

                int averageDepth = depthSum / (scale * scale);
                int bestId = 0;
                int bestCount = -1;
                for (int id = 0; id < 64; id++) {
                    if (colorCounts[id] > bestCount) {
                        bestCount = colorCounts[id];
                        bestId = id;
                    }
                }
                MapColor dominant = MapColor.byId(bestId);

                MapColor.Brightness brightness;
                if (dominant == MapColor.WATER) {
                    double d = averageDepth * 0.1 + ((px + py) & 1) * 0.2;
                    brightness = d < 0.5
                            ? MapColor.Brightness.HIGH
                            : (d > 0.9 ? MapColor.Brightness.LOW : MapColor.Brightness.NORMAL);
                } else {
                    double d = (heightSum - previousHeight) * 4.0 / (scale + 4)
                            + (((px + py) & 1) - 0.5) * 0.4;
                    brightness = d > 0.6
                            ? MapColor.Brightness.HIGH
                            : (d < -0.6 ? MapColor.Brightness.LOW : MapColor.Brightness.NORMAL);
                }
                previousHeight = heightSum;
                out[index] = dominant.getPackedId(brightness);
            }
        }
        return out;
    }
}
