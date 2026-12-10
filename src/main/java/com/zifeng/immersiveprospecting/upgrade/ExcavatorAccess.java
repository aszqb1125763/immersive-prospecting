package com.zifeng.immersiveprospecting.upgrade;

import blusunrize.immersiveengineering.api.multiblocks.blocks.env.IMultiblockContext;
import blusunrize.immersiveengineering.api.multiblocks.blocks.env.IMultiblockLevel;
import blusunrize.immersiveengineering.api.multiblocks.blocks.logic.IMultiblockBE;
import blusunrize.immersiveengineering.api.multiblocks.blocks.registry.MultiblockBlockEntityMaster;
import blusunrize.immersiveengineering.common.blocks.multiblocks.logic.ExcavatorLogic;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.Collections;
import java.util.Map;
import java.util.WeakHashMap;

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

    /**
     * 结构原点 → 主方块位置 的缓存。
     *
     * <p>主方块定位在某些结构摆放方式下拿不到 Dummy 的 registration 偏移，
     * 需要扫一遍结构范围；缓存命中时每 tick 只查一次方块实体。
     */
    private static final Map<BlockPos, BlockPos> MASTER_CACHE =
            Collections.synchronizedMap(new WeakHashMap<>());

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
        try {
            BlockEntity originBe = level.getRawLevel().getBlockEntity(origin);
            if (originBe instanceof IMultiblockBE<?> multiblock) {
                BlockPos inMb = multiblock.getHelper().getMultiblock().masterPosInMB();
                if (inMb != null && !inMb.equals(BlockPos.ZERO)) {
                    return origin.offset(inMb);
                }
            }
        } catch (Throwable ignored) {
            // Dummy 的 helper 还没初始化时拿不到偏移，交给 masterOf 的兜底扫描
        }
        return origin;
    }

    public static BlockEntity masterOf(IMultiblockContext<?> context) {
        IMultiblockLevel level = context.getLevel();
        Level raw = level.getRawLevel();
        BlockPos origin = level.getAbsoluteOrigin();

        BlockPos cached = MASTER_CACHE.get(origin);
        if (cached != null) {
            BlockEntity be = raw.getBlockEntity(cached);
            if (isExcavator(be)) {
                return be;
            }
            MASTER_CACHE.remove(origin);
        }

        BlockEntity direct = raw.getBlockEntity(masterPos(level));
        if (isExcavator(direct)) {
            MASTER_CACHE.put(origin, direct.getBlockPos());
            return direct;
        }

        // 兜底：结构可能被旋转（原点与 form 的基准不同），按原点周围 ±8 扫一遍；
        // 命中后写缓存，之后每 tick 只查一次方块实体
        for (int dx = -8; dx <= 8; dx++) {
            for (int dy = -2; dy <= 8; dy++) {
                for (int dz = -8; dz <= 8; dz++) {
                    BlockEntity candidate = raw.getBlockEntity(origin.offset(dx, dy, dz));
                    if (isExcavator(candidate)) {
                        MASTER_CACHE.put(origin, candidate.getBlockPos());
                        return candidate;
                    }
                }
            }
        }
        return null;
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
