package com.zifeng.immersiveprospecting;

import blusunrize.immersiveengineering.api.excavator.ExcavatorHandler;
import blusunrize.immersiveengineering.api.excavator.MineralMix;
import blusunrize.immersiveengineering.api.excavator.MineralVein;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ColumnPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.util.Collection;

/**
 * 处理客户端的传送请求。
 *
 * 安全要点：
 * - 只接受矿脉中心坐标，服务端重新查矿脉表校验（容差 64 格），不信任客户端其它数据；
 * - 必须 OP 权限等级 ≥ 2（与命令方块/作弊同档）。
 */
public final class TeleportHandler {
    private static final double MATCH_TOLERANCE = 64.0;

    private TeleportHandler() {
    }

    public static void handle(TeleportRequestPayload payload, IPayloadContext context) {
        if (!(context.player() instanceof ServerPlayer player)) {
            return;
        }
        if (!player.hasPermissions(2)) {
            player.displayClientMessage(
                    Component.translatable("message.immersiveprospecting.no_permission")
                            .withStyle(ChatFormatting.RED), true);
            return;
        }

        ServerLevel level = player.serverLevel();
        MineralVein target = findVein(level, payload.x(), payload.z());
        if (target == null) {
            player.displayClientMessage(
                    Component.translatable("message.immersiveprospecting.teleport_missing")
                            .withStyle(ChatFormatting.RED), true);
            return;
        }

        ColumnPos center = target.getPos();
        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, center.x(), center.z());
        player.teleportTo(level, center.x() + 0.5, surface + 1.0, center.z() + 0.5,
                player.getYRot(), player.getXRot());
        level.playSound(null, center.x() + 0.5, surface + 0.5, center.z() + 0.5,
                SoundEvents.ENDERMAN_TELEPORT, SoundSource.PLAYERS, 0.8f, 1.1f);

        player.displayClientMessage(
                Component.translatable("message.immersiveprospecting.teleported",
                                Component.translatable(MineralMix.getTranslationKey(target.getMineralName())))
                        .withStyle(ChatFormatting.AQUA), true);
    }

    private static MineralVein findVein(ServerLevel level, int x, int z) {
        Collection<MineralVein> all;
        try {
            all = ExcavatorHandler.getMineralVeinList().get(level.dimension());
        } catch (Exception e) {
            return null;
        }
        MineralVein best = null;
        double bestDistance = MATCH_TOLERANCE;
        for (MineralVein vein : all) {
            ColumnPos center = vein.getPos();
            double distance = Math.hypot(center.x() - (double) x, center.z() - (double) z);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = vein;
            }
        }
        return best;
    }
}
