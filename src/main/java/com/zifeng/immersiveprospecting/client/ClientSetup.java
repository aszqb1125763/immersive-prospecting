package com.zifeng.immersiveprospecting.client;

import com.zifeng.immersiveprospecting.ImmersiveProspectingMod;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/** 客户端注册（菜单 → 界面） */
@EventBusSubscriber(modid = ImmersiveProspectingMod.MODID, value = Dist.CLIENT)
public final class ClientSetup {

    private ClientSetup() {
    }

    @SubscribeEvent
    public static void onRegisterScreens(RegisterMenuScreensEvent event) {
        event.register(ImmersiveProspectingMod.EXCAVATOR_MENU.get(), ExcavatorUpgradeScreen::new);
    }
}
