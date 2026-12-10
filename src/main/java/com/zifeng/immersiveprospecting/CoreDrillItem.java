package com.zifeng.immersiveprospecting;

import blusunrize.immersiveengineering.api.excavator.ExcavatorHandler;
import blusunrize.immersiveengineering.api.excavator.MineralMix;
import blusunrize.immersiveengineering.api.excavator.MineralVein;
import blusunrize.immersiveengineering.api.excavator.MineralWorldInfo;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Pair;
import com.mojang.serialization.JsonOps;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/**
 * 手持岩芯钻井机。
 *
 * 右键对准方块（或脚下）就地取芯，生成一份 IE 岩芯样本并交给玩家。
 * 与 IE 原版岩芯不同，这里一次性把该点命中的<b>全部</b>候选矿脉写进样本，
 * 而不是用 {@code getRandomMineral} 随机抽一个，所以读数不会自相矛盾。
 */
public class CoreDrillItem extends Item {
    /** 取芯冷却（tick） */
    private static final int COOLDOWN = 30;

    public CoreDrillItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip,
                                net.minecraft.world.item.TooltipFlag flag) {
        tooltip.add(Component.translatable("item.immersiveprospecting.core_drill.desc")
                .withStyle(ChatFormatting.GRAY));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        player.swing(hand, true);

        if (level.isClientSide) {
            return InteractionResultHolder.success(stack);
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResultHolder.pass(stack);
        }
        if (serverPlayer.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        BlockPos pos = targetPos(player);

        List<Pair<MineralVein, Integer>> found = queryVeins(level, pos);
        ItemStack sample = makeCoresample(serverPlayer.serverLevel(), pos, found);
        if (!sample.isEmpty()) {
            serverPlayer.getInventory().placeItemBackInInventory(sample);
        }

        if (found.isEmpty()) {
            serverPlayer.displayClientMessage(
                    Component.translatable("message.immersiveprospecting.no_vein").withStyle(ChatFormatting.GRAY),
                    true);
        } else {
            MutableComponent names = Component.empty();
            int shown = Math.min(found.size(), 4);
            for (int i = 0; i < shown; i++) {
                if (i > 0) {
                    names.append(Component.literal("、"));
                }
                names.append(Component.translatable(MineralMix.getTranslationKey(
                        found.get(i).getFirst().getMineralName())));
            }
            if (found.size() > shown) {
                names.append(Component.literal(" 等 " + found.size() + " 条"));
            }
            serverPlayer.displayClientMessage(
                    Component.translatable("message.immersiveprospecting.sample", names)
                            .withStyle(ChatFormatting.GOLD),
                    true);
        }

        serverPlayer.getCooldowns().addCooldown(this, COOLDOWN);
        return InteractionResultHolder.success(stack);
    }

    /** 优先取准星所指方块，够不到就用脚下 */
    private static BlockPos targetPos(Player player) {
        HitResult hit = player.pick(5.0D, 0.0F, false);
        if (hit instanceof BlockHitResult blockHit && blockHit.getType() == HitResult.Type.BLOCK) {
            return blockHit.getBlockPos();
        }
        return player.blockPosition();
    }

    /**
     * 该点命中的全部候选矿脉，按权重降序。
     * 用 getAllVeins 而不是 getRandomMineral，保证同一坐标每次读数一致。
     */
    private static List<Pair<MineralVein, Integer>> queryVeins(Level level, BlockPos pos) {
        MineralWorldInfo info = null;
        try {
            info = ExcavatorHandler.getMineralWorldInfo(level, pos);
        } catch (Exception ignored) {
            // 该点不在任何矿脉影响范围内
        }
        if (info == null) {
            return List.of();
        }
        List<Pair<MineralVein, Integer>> veins = new ArrayList<>(info.getAllVeins());
        veins.sort(Comparator.comparingInt((Pair<MineralVein, Integer> p) -> p.getSecond()).reversed());
        return veins;
    }

    /** 用 IE 的 coresample_data 组件构造岩芯样本 */
    private static ItemStack makeCoresample(ServerLevel level, BlockPos pos, List<Pair<MineralVein, Integer>> found) {
        JsonObject root = new JsonObject();
        root.addProperty("id", "immersiveengineering:coresample");
        root.addProperty("count", 1);

        JsonObject components = new JsonObject();
        JsonObject data = new JsonObject();

        JsonObject position = new JsonObject();
        position.addProperty("dimension", level.dimension().location().toString());
        position.addProperty("x", pos.getX());
        position.addProperty("z", pos.getZ());
        data.add("position", position);

        int totalWeight = 0;
        for (Pair<MineralVein, Integer> pair : found) {
            totalWeight += Math.max(1, pair.getSecond());
        }

        JsonArray veins = new JsonArray();
        for (Pair<MineralVein, Integer> pair : found) {
            MineralVein vein = pair.getFirst();
            JsonObject entry = new JsonObject();
            entry.addProperty("mineral", vein.getMineralName().toString());
            entry.addProperty("depletion", vein.getDepletion());
            entry.addProperty("saturation", 1.0d);
            entry.addProperty("percentage", (double) Math.max(1, pair.getSecond()) / totalWeight);
            veins.add(entry);
        }
        data.add("veins", veins);
        data.addProperty("timestamp", 0L);

        components.add("immersiveengineering:coresample_data", data);
        root.add("components", components);

        RegistryOps<JsonElement> ops = level.registryAccess().createSerializationContext(JsonOps.INSTANCE);
        return ItemStack.CODEC.parse(ops, root).result().orElse(ItemStack.EMPTY);
    }
}
