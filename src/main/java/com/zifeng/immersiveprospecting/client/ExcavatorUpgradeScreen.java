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

    /** 空槽时的橙色提示边框（槽位本体已经画在贴图里） */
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

        // 槽位、物品栏格、边框全部在贴图里；只在空槽时叠一圈橙色提示
        if (this.menu.hasUpgrade()) {
            return;
        }
        for (Slot slot : this.menu.slots) {
            if (slot.index != 0) {
                continue;
            }
            int x = this.leftPos + slot.x - 1;
            int y = this.topPos + slot.y - 1;
            graphics.fill(x, y, x + 18, y + 1, SLOT_HINT);
            graphics.fill(x, y + 17, x + 18, y + 18, SLOT_HINT);
            graphics.fill(x, y, x + 1, y + 18, SLOT_HINT);
            graphics.fill(x + 17, y, x + 18, y + 18, SLOT_HINT);
        }
    }
}
