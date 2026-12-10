package com.zifeng.immersiveprospecting.client;

import blusunrize.immersiveengineering.client.gui.IEContainerScreen;
import com.zifeng.immersiveprospecting.menu.ExcavatorUpgradeMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;

/**
 * 【模块：界面】斗轮采矿机的插件界面（沉浸工程机器风格）。
 *
 * <p>贴图只提供外框与背景；插件槽按 {@code slot.x / slot.y} 实时绘制，
 * 视觉范围与点击范围严格一致（16×16）。
 */
public class ExcavatorUpgradeScreen extends IEContainerScreen<ExcavatorUpgradeMenu> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("immersiveprospecting", "textures/gui/excavator_upgrades.png");

    /** 插件槽：深色内凹 + 橙色高光（沉浸机器的升级槽调性） */
    private static final int SLOT_FILL = 0xFF141414;
    private static final int SLOT_DARK = 0xFF000000;
    private static final int SLOT_LIGHT = 0xFF6E6E6E;
    /** 空槽时的橙色提示边框 */
    private static final int SLOT_HINT = 0xFFDE8A30;

    public ExcavatorUpgradeScreen(ExcavatorUpgradeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, TEXTURE);
        this.imageWidth = 176;
        this.imageHeight = 142;
        this.inventoryLabelY = 52;
    }

    @Override
    protected void drawBackgroundTexture(GuiGraphics graphics) {
        super.drawBackgroundTexture(graphics);

        boolean empty = !this.menu.hasUpgrade();
        for (Slot slot : this.menu.slots) {
            // 只画插件槽（索引 0），背包用贴图里的原版格子
            if (slot.index != 0) {
                continue;
            }
            int x = this.leftPos + slot.x;
            int y = this.topPos + slot.y;

            graphics.fill(x, y, x + 16, y + 16, SLOT_FILL);
            graphics.fill(x, y, x + 16, y + 1, SLOT_DARK);
            graphics.fill(x, y, x + 1, y + 16, SLOT_DARK);
            graphics.fill(x, y + 15, x + 16, y + 16, SLOT_LIGHT);
            graphics.fill(x + 15, y, x + 16, y + 16, SLOT_LIGHT);
            // 空槽时用橙色描边提示「这里可以装插件」
            if (empty) {
                graphics.fill(x, y, x + 16, y + 1, SLOT_HINT);
                graphics.fill(x, y + 15, x + 16, y + 16, SLOT_HINT);
                graphics.fill(x, y, x + 1, y + 16, SLOT_HINT);
                graphics.fill(x + 15, y, x + 16, y + 16, SLOT_HINT);
            }
        }
    }
}
