package com.zifeng.immersiveprospecting.upgrade;

import blusunrize.immersiveengineering.api.multiblocks.blocks.env.IMultiblockContext;
import blusunrize.immersiveengineering.api.multiblocks.blocks.env.IMultiblockLevel;
import blusunrize.immersiveengineering.api.multiblocks.blocks.logic.IMultiblockBE;
import blusunrize.immersiveengineering.api.multiblocks.blocks.registry.MultiblockBlockEntityMaster;
import blusunrize.immersiveengineering.common.blocks.multiblocks.logic.ExcavatorLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;

/**
 * 【模块：定位与物品判定】
 *
 * <p>定位：主方块在哪、是不是挖掘机。
 *
 * <p>矿机自带一个插件槽，无需组件解锁；插件只接受本模组的 4 个等级物品。
 */
public final class ExcavatorAccess {

    /** 插件槽数量：固定 1 个，矿机自带 */
    public static final int SLOTS = 1;

    private ExcavatorAccess() {
    }

    // ---------------------------------------------------------------- 定位

    /**
     * 主方块坐标 = 结构原点 + 注册表里的主方块偏移。
     *
     * <p>不能直接用 {@code getAbsoluteOrigin()}：那是结构原点，方块实体通常是 Dummy。
     */
    public static BlockPos masterPos(IMultiblockLevel level) {
        BlockPos origin = level.getAbsoluteOrigin();
        BlockEntity originBe = level.getRawLevel().getBlockEntity(origin);
        if (originBe instanceof IMultiblockBE<?> multiblock) {
            return origin.offset(multiblock.getHelper().getMultiblock().masterPosInMB());
        }
        return origin;
    }

    public static BlockEntity masterOf(IMultiblockContext<?> context) {
        BlockEntity master = context.getLevel().getRawLevel()
                .getBlockEntity(masterPos(context.getLevel()));
        return isExcavator(master) ? master : null;
    }

    public static boolean isExcavator(BlockEntity blockEntity) {
        return blockEntity instanceof MultiblockBlockEntityMaster<?> master
                && master.getHelper().getState() instanceof ExcavatorLogic.State;
    }

    // ---------------------------------------------------------------- 物品

    /** 插件槽只接受本模组的 4 个等级插件 */
    public static boolean isUpgrade(ItemStack stack) {
        return stack != null && !stack.isEmpty() && stack.getItem() instanceof ExcavatorUpgradeItem;
    }
}
