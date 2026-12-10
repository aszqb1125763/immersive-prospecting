package com.zifeng.immersiveprospecting;

import com.zifeng.immersiveprospecting.menu.ExcavatorUpgradeMenu;
import com.zifeng.immersiveprospecting.upgrade.ExcavatorUpgradeItem;
import com.zifeng.immersiveprospecting.upgrade.PipelineItem;
import blusunrize.immersiveengineering.common.gui.IEContainerMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.attachment.AttachmentType;

/**
 * Immersive Prospecting —— 沉浸工程探矿附属。
 *
 * 提供两件探矿物品，以及斗轮采矿机的插件系统（与 MekEnthalpy 的插件风格兼容）。
 */
@Mod(ImmersiveProspectingMod.MODID)
public class ImmersiveProspectingMod {
    public static final String MODID = "immersiveprospecting";

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MODID);
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(NeoForgeRegistries.ATTACHMENT_TYPES, MODID);
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, MODID);

    /** 手持岩芯钻井机 */
    public static final DeferredItem<Item> CORE_DRILL = ITEMS.register("core_drill",
            () -> new CoreDrillItem(new Item.Properties().stacksTo(1)));

    /** 矿脉扫描仪 */
    public static final DeferredItem<Item> VEIN_SCANNER = ITEMS.register("vein_scanner",
            () -> new VeinScannerItem(new Item.Properties().stacksTo(1)));

    /** 产出升级 1 级：单次窗口 2 个，耗电 ×1.5 */
    public static final DeferredItem<Item> OUTPUT_UPGRADE_1 = ITEMS.register("output_upgrade_1",
            () -> new ExcavatorUpgradeItem(ExcavatorUpgradeItem.Tier.T1, new Item.Properties().stacksTo(1)));

    /** 产出升级 2 级：单次窗口 4 个，耗电 ×3 */
    public static final DeferredItem<Item> OUTPUT_UPGRADE_2 = ITEMS.register("output_upgrade_2",
            () -> new ExcavatorUpgradeItem(ExcavatorUpgradeItem.Tier.T2, new Item.Properties().stacksTo(1)));

    /** 产出升级 3 级：单次窗口 8 个，耗电 ×6 */
    public static final DeferredItem<Item> OUTPUT_UPGRADE_3 = ITEMS.register("output_upgrade_3",
            () -> new ExcavatorUpgradeItem(ExcavatorUpgradeItem.Tier.T3, new Item.Properties().stacksTo(1)));

    /** 产出升级 4 级：单次窗口 16 个，耗电 ×12 */
    public static final DeferredItem<Item> OUTPUT_UPGRADE_4 = ITEMS.register("output_upgrade_4",
            () -> new ExcavatorUpgradeItem(ExcavatorUpgradeItem.Tier.T4, new Item.Properties().stacksTo(1)));

    // ---------------------------------------------------------------- 流水线中间物
    // 4 个插件不再由工作台直出，而是走 IE 的机器链条：合金炉 → 压模 → 灌装机 → 电弧炉。

    /** 粗制机架：合金炉（铁 + 镍）产出的第一道中间物 */
    public static final DeferredItem<Item> RAW_FRAME = ITEMS.register("raw_frame",
            () -> new PipelineItem("item.immersiveprospecting.raw_frame.desc", new Item.Properties()));

    /** 探矿核心：压模（mold_plate）压制粗制机架 */
    public static final DeferredItem<Item> PROSPECTING_CORE = ITEMS.register("prospecting_core",
            () -> new PipelineItem("item.immersiveprospecting.prospecting_core.desc", new Item.Properties()));

    /** 伺服驱动：压模（mold_gear）压制钢锭 */
    public static final DeferredItem<Item> SERVO_DRIVE = ITEMS.register("servo_drive",
            () -> new PipelineItem("item.immersiveprospecting.servo_drive.desc", new Item.Properties()));

    /** 通量矩阵：灌装机用红石酸蚀刻伺服驱动 */
    public static final DeferredItem<Item> FLUX_MATRIX = ITEMS.register("flux_matrix",
            () -> new PipelineItem("item.immersiveprospecting.flux_matrix.desc", new Item.Properties()));

    /** 量子核心：电弧炉熔炼通量矩阵（银锭作添加剂） */
    public static final DeferredItem<Item> QUANTUM_CORE = ITEMS.register("quantum_core",
            () -> new PipelineItem("item.immersiveprospecting.quantum_core.desc", new Item.Properties()));

    /** 稳定量子核心：灌装机用生物柴油稳定量子核心 */
    public static final DeferredItem<Item> STABILIZED_CORE = ITEMS.register("stabilized_core",
            () -> new PipelineItem("item.immersiveprospecting.stabilized_core.desc", new Item.Properties()));


    /** 采矿机插件槽界面 */
    public static final DeferredHolder<MenuType<?>, MenuType<ExcavatorUpgradeMenu>> EXCAVATOR_MENU =
            MENUS.register("excavator_upgrades", () -> IMenuTypeExtension.create(
                    (id, inventory, data) -> createClientExcavatorMenu(id, inventory)));

    public ImmersiveProspectingMod(IEventBus modBus) {
        ITEMS.register(modBus);
        ATTACHMENTS.register(modBus);
        // 挖掘机插件数据挂到方块实体的 Attachment
        com.zifeng.immersiveprospecting.upgrade.ExcavatorUpgradesHolder.register();
        MENUS.register(modBus);
        modBus.addListener(ImmersiveProspectingMod::registerPayloads);
        modBus.addListener(ImmersiveProspectingMod::buildCreativeTabs);
        // 服务器启动时自动跑一次插件数值自检（结果写日志）
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(ProspectingSelfTest::onServerStarted);
    }

    private static ExcavatorUpgradeMenu createClientExcavatorMenu(int id, Inventory inventory) {
        return ExcavatorUpgradeMenu.clientMenu(EXCAVATOR_MENU.get(), id, inventory);
    }

    /** 放进「工具与实用物品」创造栏 */
    private static void buildCreativeTabs(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey().equals(CreativeModeTabs.TOOLS_AND_UTILITIES)) {
            event.accept(CORE_DRILL.get());
            event.accept(VEIN_SCANNER.get());
            event.accept(OUTPUT_UPGRADE_1.get());
            event.accept(OUTPUT_UPGRADE_2.get());
            event.accept(OUTPUT_UPGRADE_3.get());
            event.accept(OUTPUT_UPGRADE_4.get());
            event.accept(RAW_FRAME.get());
            event.accept(PROSPECTING_CORE.get());
            event.accept(SERVO_DRIVE.get());
            event.accept(FLUX_MATRIX.get());
            event.accept(QUANTUM_CORE.get());
            event.accept(STABILIZED_CORE.get());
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
