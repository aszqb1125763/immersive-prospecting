package com.zifeng.immersiveprospecting.menu;

import blusunrize.immersiveengineering.common.gui.IEContainerMenu;
import com.zifeng.immersiveprospecting.upgrade.ExcavatorAccess;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * 【模块：菜单】斗轮采矿机的插件界面。
 *
 * <p>**矿机自带 1 个插件槽，打开就有，不需要组件解锁。**
 * 插件槽只接受本模组的 4 个等级插件，放进去立即生效。
 *
 * <p>布局（贴图 176×120，格子 16×16）：
 * <pre>
 *   插件槽        (8, 24)
 *   物品栏标签    y=56
 *   玩家背包      (8+col*18, 66+row*18)
 *   快捷栏        (8+col*18, 124)
 * </pre>
 */
public class ExcavatorUpgradeMenu extends IEContainerMenu {

    public static final int UPGRADE_INDEX = 0;

    private final Container container;

    public static ExcavatorUpgradeMenu serverMenu(MenuType<?> type, int id, Inventory inventory,
                                                  BlockEntity blockEntity) {
        return new ExcavatorUpgradeMenu(IEContainerMenu.blockCtx(type, id, blockEntity), inventory, blockEntity);
    }

    public static ExcavatorUpgradeMenu clientMenu(MenuType<?> type, int id, Inventory inventory) {
        return new ExcavatorUpgradeMenu(IEContainerMenu.clientCtx(type, id), inventory, null);
    }

    private ExcavatorUpgradeMenu(MenuContext menuContext, Inventory inventory, BlockEntity blockEntity) {
        super(menuContext);
        Player player = inventory.player;
        this.container = player.level().isClientSide
                ? new SimpleContainer(1)
                : new ExcavatorUpgradesContainer(blockEntity);

        // 唯一的插件槽：自带、无需解锁、只收 4 个等级插件
        this.addSlot(new Slot(container, UPGRADE_INDEX, 8, 24) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return ExcavatorAccess.isUpgrade(stack);
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });

        // 玩家背包
        int invY = 62;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(inventory, col + row * 9 + 9, 8 + col * 18, invY + row * 18));
            }
        }
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(inventory, col, 8 + col * 18, invY + 58));
        }
    }

    /** 当前是否有插件 */
    public boolean hasUpgrade() {
        return !container.getItem(UPGRADE_INDEX).isEmpty();
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = this.slots.get(index);
        if (slot == null || !slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack copy = stack.copy();
        if (index == 0) {
            if (!this.moveItemStackTo(stack, 1, this.slots.size(), true)) {
                return ItemStack.EMPTY;
            }
        } else if (!this.moveItemStackTo(stack, 0, 1, false)) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return copy;
    }
}
