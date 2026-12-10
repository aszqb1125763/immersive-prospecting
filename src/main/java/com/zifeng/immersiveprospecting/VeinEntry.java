package com.zifeng.immersiveprospecting;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;

/**
 * 一条矿脉的客户端快照。
 *
 * @param mineral  矿脉配方 ID（immersiveengineering:mineral/xxx）
 * @param x        矿脉中心 X（方块坐标）
 * @param z        矿脉中心 Z（方块坐标）
 * @param radius   矿脉半径（方块）
 * @param depletion 已开采次数（IE 的 depletion，达到 mineralVeinYield 即枯竭）
 * @param weight   矿脉权重，-1 表示未知
 */
public record VeinEntry(String mineral, int x, int z, int radius, int depletion, int weight) {

    public static final StreamCodec<RegistryFriendlyByteBuf, VeinEntry> STREAM_CODEC =
            StreamCodec.composite(
                    ByteBufCodecs.STRING_UTF8, VeinEntry::mineral,
                    ByteBufCodecs.VAR_INT, VeinEntry::x,
                    ByteBufCodecs.VAR_INT, VeinEntry::z,
                    ByteBufCodecs.VAR_INT, VeinEntry::radius,
                    ByteBufCodecs.VAR_INT, VeinEntry::depletion,
                    ByteBufCodecs.VAR_INT, VeinEntry::weight,
                    VeinEntry::new
            );

    /** 同一矿脉的判定（服务端只发一次，客户端用来比较选中状态） */
    public boolean sameVein(VeinEntry other) {
        return other != null
                && this.x == other.x
                && this.z == other.z
                && this.mineral.equals(other.mineral);
    }

    public double distanceTo(int worldX, int worldZ) {
        double dx = this.x - (double) worldX;
        double dz = this.z - (double) worldZ;
        return Math.sqrt(dx * dx + dz * dz);
    }
}
