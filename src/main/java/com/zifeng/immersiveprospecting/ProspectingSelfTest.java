package com.zifeng.immersiveprospecting;

import com.mojang.logging.LogUtils;
import com.zifeng.immersiveprospecting.upgrade.ExcavatorStats;
import com.zifeng.immersiveprospecting.upgrade.ExcavatorUpgrades;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeManager;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import org.slf4j.Logger;

/**
 * 开发自检：服务器启动时验证
 *
 * <ol>
 *   <li>4 个等级插件的单次产量与耗电倍率（按 IE 真实节奏：1 个 / 45 tick、4096 Flux/tick）</li>
 *   <li>10 个流水线配方全部被数据包加载（缺一个就说明 JSON 写错或物品 id 不存在）</li>
 * </ol>
 */
public final class ProspectingSelfTest {

    private static final Logger LOGGER = LogUtils.getLogger();

    private static final String[] PIPELINE_RECIPES = {
            "raw_frame", "prospecting_core", "servo_drive",
            "flux_matrix", "quantum_core", "stabilized_core",
            "output_upgrade_1", "output_upgrade_2", "output_upgrade_3", "output_upgrade_4"
    };

    private ProspectingSelfTest() {
    }

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        LOGGER.info("{}", report(event.getServer().getRecipeManager()));
    }

    public static String report(RecipeManager recipeManager) {
        StringBuilder sb = new StringBuilder("\n===== Excavator Plugin SelfTest =====");

        Item[] upgrades = {
                ImmersiveProspectingMod.OUTPUT_UPGRADE_1.get(),
                ImmersiveProspectingMod.OUTPUT_UPGRADE_2.get(),
                ImmersiveProspectingMod.OUTPUT_UPGRADE_3.get(),
                ImmersiveProspectingMod.OUTPUT_UPGRADE_4.get()
        };
        int[] expectedOutput = {2, 4, 8, 16};
        double[] expectedCost = {1.5, 3, 6, 12};

        sb.append("\n[Tiers]");
        boolean ok = true;
        for (int i = 0; i < upgrades.length; i++) {
            ExcavatorUpgrades data = new ExcavatorUpgrades();
            data.setUpgrade(new ItemStack(upgrades[i]));
            ExcavatorStats stats = ExcavatorStats.of(data);
            boolean pass = stats.outputPerDig() == expectedOutput[i]
                    && Math.abs(stats.energyCostMultiplier() - expectedCost[i]) < 1.0e-6;
            ok &= pass;
            sb.append("\n  tier ").append(i + 1)
                    .append(" -> ").append(stats.outputPerDig()).append(" per dig")
                    .append(", cost x").append(String.format("%.1f", stats.energyCostMultiplier()))
                    .append(", rate ").append(String.format("%.2f", stats.outputPerDig() * 20.0 / 45.0)).append("/s")
                    .append(pass ? " OK" : " FAIL");
        }

        ExcavatorStats none = ExcavatorStats.of(new ExcavatorUpgrades());
        sb.append("\n[Empty] ").append(none.outputPerDig()).append(" per dig")
                .append(", cost x").append(String.format("%.1f", none.energyCostMultiplier()));
        sb.append("\n[Baseline] vanilla = 0.44/s at 4096 Flux/t, 1 item per 45 ticks");

        sb.append("\n[Recipes]");
        int found = 0;
        for (String id : PIPELINE_RECIPES) {
            ResourceLocation key = ResourceLocation.fromNamespaceAndPath(ImmersiveProspectingMod.MODID, id);
            boolean present = recipeManager.byKey(key).isPresent();
            found += present ? 1 : 0;
            sb.append("\n  ").append(id).append(present ? " OK" : " MISSING");
        }
        ok &= found == PIPELINE_RECIPES.length;
        sb.append("\n[Recipes] ").append(found).append("/").append(PIPELINE_RECIPES.length);

        sb.append("\n[Result] ").append(ok ? "ALL PASS" : "SOME FAILED");
        return sb.toString();
    }
}
