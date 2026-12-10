package com.zifeng.immersiveprospecting;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 客户端 -> 服务端：请求传送到某处矿脉。
 * 只传矿脉中心坐标，服务端会重新查矿脉表校验，不信任客户端给的其它数据。
 */
public record TeleportRequestPayload(int x, int z) implements CustomPacketPayload {

    public static final Type<TeleportRequestPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(ImmersiveProspectingMod.MODID, "teleport_request"));

    public static final StreamCodec<RegistryFriendlyByteBuf, TeleportRequestPayload> STREAM_CODEC =
            StreamCodec.composite(
                    net.minecraft.network.codec.ByteBufCodecs.VAR_INT, TeleportRequestPayload::x,
                    net.minecraft.network.codec.ByteBufCodecs.VAR_INT, TeleportRequestPayload::z,
                    TeleportRequestPayload::new
            );

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
