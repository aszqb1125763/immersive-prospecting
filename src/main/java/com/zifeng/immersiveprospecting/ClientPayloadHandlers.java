package com.zifeng.immersiveprospecting;

import com.zifeng.immersiveprospecting.client.VeinMapScreen;
import net.minecraft.client.Minecraft;
import net.neoforged.neoforge.network.handling.IPayloadContext;

/**
 * 客户端包处理。只在物理客户端加载。
 */
public final class ClientPayloadHandlers {
    private ClientPayloadHandlers() {
    }

    public static void handle(ProspectResponsePayload payload, IPayloadContext context) {
        context.enqueueWork(() -> Minecraft.getInstance().setScreen(new VeinMapScreen(payload)));
    }
}
