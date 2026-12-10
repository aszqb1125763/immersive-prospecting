package com.zifeng.immersiveprospecting;

import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Immersive Prospecting —— 沉浸工程探矿附属。
 *
 * 提供两件物品：
 * - 手持岩芯钻井机（core_drill）：就地取芯，得到 IE 岩芯样本；
 * - 矿脉扫描仪（vein_scanner）：按住右键扫描，打开真实矿脉分布图。
 */
@Mod(ImmersiveProspectingMod.MODID)
public class ImmersiveProspectingMod {
    public static final String MODID = "immersiveprospecting";

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);

    /** 手持岩芯钻井机 */
    public static final DeferredItem<Item> CORE_DRILL = ITEMS.register("core_drill",
            () -> new CoreDrillItem(new Item.Properties().stacksTo(1)));

    /** 矿脉扫描仪 */
    public static final DeferredItem<Item> VEIN_SCANNER = ITEMS.register("vein_scanner",
            () -> new VeinScannerItem(new Item.Properties().stacksTo(1)));

    public ImmersiveProspectingMod(IEventBus modBus) {
        ITEMS.register(modBus);
        modBus.addListener(ImmersiveProspectingMod::registerPayloads);
        modBus.addListener(ImmersiveProspectingMod::buildCreativeTabs);
    }

    /** 放进「工具与实用物品」创造栏，方便测试拿取 */
    private static void buildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(CreativeModeTabs.TOOLS_AND_UTILITIES)) {
            event.accept(CORE_DRILL.get());
            event.accept(VEIN_SCANNER.get());
        }
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToServer(TeleportRequestPayload.TYPE, TeleportRequestPayload.STREAM_CODEC,
                TeleportHandler::handle);
        if (FMLEnvironment.dist == Dist.CLIENT) {
            registrar.playToClient(ProspectResponsePayload.TYPE, ProspectResponsePayload.STREAM_CODEC,
                    ClientPayloadHandlers::handle);
        } else {
            // 专用服务器上不加载任何客户端类
            registrar.playToClient(ProspectResponsePayload.TYPE, ProspectResponsePayload.STREAM_CODEC,
                    (payload, context) -> {
                    });
        }
    }
}
