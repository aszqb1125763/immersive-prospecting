package com.zifeng.immersiveprospecting;

import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/**
 * 服务端 -> 客户端：一次扫描的结果。
 *
 * @param veins         范围内的矿脉
 * @param originX       玩家扫描时所在 X
 * @param originZ       玩家扫描时所在 Z
 * @param range         扫描半径
 * @param canTeleport   玩家是否有 OP 权限（决定显示传送按钮还是光柱提示）
 * @param mapPixels     底图边长（像素）
 * @param mapScale      每个像素覆盖的方块数
 * @param mapCompressed 底图是否 GZIP 压缩过（地形数据重复度高，压缩率很好）
 * @param mapColors     底图，逐像素的 {@code MapColor} 打包值（id&lt;&lt;2 | brightness），0 表示未加载
 */
public record ProspectResponsePayload(
        List<VeinEntry> veins,
        int originX,
        int originZ,
        int range,
        boolean canTeleport,
        int mapPixels,
        int mapScale,
        boolean mapCompressed,
        byte[] mapColors
) implements CustomPacketPayload {

    public static final Type<ProspectResponsePayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(ImmersiveProspectingMod.MODID, "scan_result"));

    public static final StreamCodec<RegistryFriendlyByteBuf, ProspectResponsePayload> STREAM_CODEC =
            new StreamCodec<>() {
                @Override
                public ProspectResponsePayload decode(RegistryFriendlyByteBuf buf) {
                    int count = buf.readVarInt();
                    List<VeinEntry> list = new ArrayList<>(Math.min(count, 64));
                    for (int i = 0; i < count; i++) {
                        list.add(VeinEntry.STREAM_CODEC.decode(buf));
                    }
                    int originX = buf.readVarInt();
                    int originZ = buf.readVarInt();
                    int range = buf.readVarInt();
                    boolean canTeleport = buf.readBoolean();
                    int mapPixels = buf.readVarInt();
                    int mapScale = buf.readVarInt();
                    boolean mapCompressed = buf.readBoolean();
                    byte[] mapColors = buf.readByteArray();
                    return new ProspectResponsePayload(list, originX, originZ, range, canTeleport,
                            mapPixels, mapScale, mapCompressed, mapColors);
                }

                @Override
                public void encode(RegistryFriendlyByteBuf buf, ProspectResponsePayload value) {
                    buf.writeVarInt(value.veins.size());
                    for (VeinEntry entry : value.veins) {
                        VeinEntry.STREAM_CODEC.encode(buf, entry);
                    }
                    buf.writeVarInt(value.originX);
                    buf.writeVarInt(value.originZ);
                    buf.writeVarInt(value.range);
                    buf.writeBoolean(value.canTeleport);
                    buf.writeVarInt(value.mapPixels);
                    buf.writeVarInt(value.mapScale);
                    buf.writeBoolean(value.mapCompressed);
                    buf.writeByteArray(value.mapColors);
                }
            };

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }

    public boolean hasMap() {
        return mapColors != null && mapPixels >= 2 && mapColors.length > 0;
    }

    /** 取出解压后的原始像素数组；失败返回空数组 */
    public byte[] rawMapColors() {
        if (!hasMap()) {
            return new byte[0];
        }
        if (!mapCompressed) {
            return mapColors;
        }
        try (GZIPInputStream in = new GZIPInputStream(new ByteArrayInputStream(mapColors))) {
            return in.readAllBytes();
        } catch (IOException e) {
            return new byte[0];
        }
    }

    /** 服务端用：GZIP 压缩地形数据 */
    public static byte[] compress(byte[] raw) {
        ByteArrayOutputStream out = new ByteArrayOutputStream(raw.length / 4 + 64);
        try (GZIPOutputStream gzip = new GZIPOutputStream(out)) {
            gzip.write(raw);
        } catch (IOException e) {
            return raw;
        }
        byte[] packed = out.toByteArray();
        return packed.length < raw.length ? packed : raw;
    }
}
