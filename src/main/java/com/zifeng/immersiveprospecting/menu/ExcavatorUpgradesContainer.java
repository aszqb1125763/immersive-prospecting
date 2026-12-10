package com.zifeng.immersiveprospecting.menu;

import com.zifeng.immersiveprospecting.upgrade.ExcavatorUpgrades;
import com.zifeng.immersiveprospecting.upgrade.ExcavatorUpgradesHolder;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * 【模块：数据层（服务端）】插件槽容器——只有一个槽。
 *
 * <p>内存容器：构造时从 Attachment 读一次，操作只改内存，{@code setChanged} 时整体写回。
 */
public class ExcavatorUpgradesContainer extends SimpleContainer {

    private final BlockEntity blockEntity;
    private boolean loading;

    public ExcavatorUpgradesContainer(BlockEntity blockEntity) {
        super(1);
        this.blockEntity = blockEntity;
        this.loading = true;
        this.setItem(0, ExcavatorUpgradesHolder.get(blockEntity).upgrade());
        this.loading = false;
    }

    @Override
    public void setChanged() {
        super.setChanged();
        if (loading || blockEntity == null) {
            return;
        }
        ExcavatorUpgrades data = new ExcavatorUpgrades();
        data.setUpgrade(this.getItem(0));
        ExcavatorUpgradesHolder.set(blockEntity, data);
    }
}
