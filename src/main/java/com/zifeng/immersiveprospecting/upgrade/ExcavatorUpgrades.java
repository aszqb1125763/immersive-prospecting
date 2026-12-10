package com.zifeng.immersiveprospecting.upgrade;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemStack;

/**
 * 【模块：数据】斗轮采矿机的插件配置——**只有一个插件槽**，矿机自带、无需解锁。
 */
public class ExcavatorUpgrades {

    private ItemStack upgrade = ItemStack.EMPTY;

    public ExcavatorUpgrades() {
    }

    public ItemStack upgrade() {
        return upgrade;
    }

    public void setUpgrade(ItemStack stack) {
        this.upgrade = stack == null || stack.isEmpty() ? ItemStack.EMPTY : stack.copyWithCount(1);
    }

    public boolean isEmpty() {
        return upgrade.isEmpty();
    }

    // ---------------------------------------------------------------- 序列化

    public static final Codec<ExcavatorUpgrades> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemStack.OPTIONAL_CODEC.fieldOf("upgrade").forGetter(ExcavatorUpgrades::upgrade)
    ).apply(instance, ExcavatorUpgrades::fromCodec));

    private static ExcavatorUpgrades fromCodec(ItemStack upgrade) {
        ExcavatorUpgrades data = new ExcavatorUpgrades();
        data.upgrade = upgrade == null ? ItemStack.EMPTY : upgrade;
        return data;
    }
}
