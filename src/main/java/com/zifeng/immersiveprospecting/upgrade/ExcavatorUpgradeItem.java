package com.zifeng.immersiveprospecting.upgrade;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * 【模块：插件物品】斗轮采矿机的产出插件，4 个等级。
 *
 * <p>矿机自带 1 个插件槽，放进去即生效，4 个等级只能选一个。
 *
 * <h3>数值基准（2026-12-11 按 IE 字节码重新实测）</h3>
 * <p>原版：{@code rotation} 每 tick +1°（配置 {@code excavator_speed}=1.0），
 * 每 45° 的 5° 窗口处理 1 个桶、产出 1 个物品 → <b>1 个 / 45 tick ≈ 0.444 个/秒</b>；
 * 每 tick 固定耗电 4096 Flux（配置 {@code excavator_consumption}=4096），
 * <b>单位能耗 ≈ 184,320 Flux/个</b>。
 *
 * <p>所以插件倍率必须按「单次窗口产出几个」来算，不能按 tick 算：
 * <pre>
 * 等级   单次窗口产量   产能（个/秒）   耗电倍率   每 tick 耗电   单位能耗
 * 原版        1            0.444          ×1           4,096      184,320
 * I           2            0.889          ×1.5         6,144      138,240
 * II          4            1.778          ×3          12,288      138,240
 * III         8            3.556          ×6          24,576      138,240
 * IV         16            7.111          ×12         49,152      138,240
 * </pre>
 *
 * <p>四级的单位能耗统一比原版低 25%，升级买到的是「更快的产出 + 更省的单位电」；
 * 能量容量按耗电倍率同步放大，缓冲时间保持原版的 15.6 tick（约 0.78 秒）。
 */
public class ExcavatorUpgradeItem extends Item {

    public enum Tier {
        T1(2, 1.5),
        T2(4, 3),
        T3(8, 6),
        T4(16, 12);

        /** 单次窗口的产出数量（原版 1 个） */
        public final int outputPerDig;
        /** 耗电倍率（原版每 tick 4096 Flux） */
        public final double costMultiplier;

        Tier(int outputPerDig, double costMultiplier) {
            this.outputPerDig = outputPerDig;
            this.costMultiplier = costMultiplier;
        }
    }

    private final Tier tier;

    public ExcavatorUpgradeItem(Tier tier, Properties properties) {
        super(properties);
        this.tier = tier;
    }

    public Tier tier() {
        return tier;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.translatable("item.immersiveprospecting.output_upgrade.desc")
                .withStyle(ChatFormatting.GRAY));
        tooltip.add(Component.translatable("item.immersiveprospecting.output_upgrade.detail",
                        tier.outputPerDig, formatMultiplier(tier.costMultiplier))
                .withStyle(ChatFormatting.DARK_AQUA));
        tooltip.add(Component.translatable("item.immersiveprospecting.output_upgrade.rate",
                        String.format("%.2f", tier.outputPerDig * 20.0 / 45.0))
                .withStyle(ChatFormatting.DARK_GRAY));
    }

    /** 1.5 → "1.5"、3.0 → "3"，避免 tooltip 出现 "3.0" */
    private static String formatMultiplier(double value) {
        return value == Math.floor(value) ? String.valueOf((int) value) : String.valueOf(value);
    }
}
