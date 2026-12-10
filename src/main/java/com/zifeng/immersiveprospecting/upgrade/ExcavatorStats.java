package com.zifeng.immersiveprospecting.upgrade;

import net.minecraft.world.item.ItemStack;

/**
 * 【模块：数值结算】矿机自带一个插件槽，插件决定「单次窗口产出」与「每 tick 耗电倍率」。
 *
 * <p>原版基准：单次窗口 1 个、每 tick 4096 Flux（详见 {@link ExcavatorUpgradeItem}）。
 * 没有插件时返回 {@link #EMPTY}，即完全走原版行为。
 */
public record ExcavatorStats(int outputPerDig, double energyCostMultiplier) {

    /** 没放插件：原版行为（单次 1 个、耗电 ×1） */
    public static final ExcavatorStats EMPTY = new ExcavatorStats(1, 1.0);

    public static ExcavatorStats of(ExcavatorUpgrades data) {
        ItemStack upgrade = data.upgrade();
        if (upgrade.isEmpty() || !(upgrade.getItem() instanceof ExcavatorUpgradeItem item)) {
            return EMPTY;
        }
        ExcavatorUpgradeItem.Tier tier = item.tier();
        return new ExcavatorStats(tier.outputPerDig, tier.costMultiplier);
    }

    /** 需要额外补的数量（原版 fillBucket 已经给了 1 个） */
    public int extraPerDig() {
        return Math.max(0, outputPerDig - 1);
    }
}
