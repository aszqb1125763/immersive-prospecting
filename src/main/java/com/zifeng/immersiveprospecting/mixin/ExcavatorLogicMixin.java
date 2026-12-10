package com.zifeng.immersiveprospecting.mixin;

import blusunrize.immersiveengineering.api.excavator.MineralMix;
import blusunrize.immersiveengineering.api.excavator.MineralVein;
import blusunrize.immersiveengineering.api.multiblocks.blocks.env.IMultiblockContext;
import blusunrize.immersiveengineering.api.multiblocks.blocks.env.IMultiblockLevel;
import blusunrize.immersiveengineering.common.blocks.multiblocks.logic.BucketWheelLogic;
import blusunrize.immersiveengineering.common.blocks.multiblocks.logic.ExcavatorLogic;
import com.zifeng.immersiveprospecting.upgrade.ExcavatorAccess;
import com.zifeng.immersiveprospecting.upgrade.ExcavatorStats;
import com.zifeng.immersiveprospecting.upgrade.ExcavatorUpgradesHolder;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.energy.EnergyStorage;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.lang.reflect.Field;

/**
 * 【模块：效果】插件决定挖掘机的产量、耗电与能量容量。
 *
 * <h3>原版真实节奏（2026-12-11 按字节码复核，别再按 tick 估算）</h3>
 * <pre>
 * rotation 每 tick +excavator_speed（默认 1.0°）
 * 每 45° 才有一个 5° 窗口（rotation % 45 > 40）
 * 窗口里只处理 1 个桶：fillBucket 填对侧桶 1 个，或把当前桶的 1 个物品丢出去
 * → 单桶 45 tick 一次，一圈 8 桶 = 360 tick 出 8 个 ≈ 0.444 个/秒
 * 耗电是每 tick 扣 excavator_consumption（默认 4096），不是每次挖矿扣
 * </pre>
 *
 * <h3>三个关键点</h3>
 * <ol>
 *   <li><b>能量容量同步放大</b>：耗电倍率 ×1.5~12，容量必须同倍率放大，
 *       否则高等级连一个 tick 的缓冲都不够（原版 64000 只够 15.6 tick）</li>
 *   <li><b>产量按「单次窗口」放大</b>：{@code fillBucket} 每次只填 1 个桶、数量 1，
 *       在 RETURN 时把这个桶的数量乘以等级产量即可；不要乘 8 个桶（曾把 1 级算成 64 个）</li>
 *   <li><b>没插件时回落原版</b>：{@code ExcavatorStats.EMPTY} 是单次 1 个、耗电 ×1、容量基础值</li>
 * </ol>
 */
@Mixin(ExcavatorLogic.class)
public class ExcavatorLogicMixin {

    private static final int BASE_CAPACITY = 64000;

    /** 上次写入的容量：值不变时跳过反射写（弱引用，方块卸载自动回收） */
    private static final java.util.Map<Object, Integer> LAST_CAPACITY =
            java.util.Collections.synchronizedMap(new java.util.WeakHashMap<>());

    private static final ThreadLocal<ExcavatorStats> CURRENT_STATS = new ThreadLocal<>();

    private static Field energyField;
    private static Field capacityField;
    private static Field receiveField;
    private static boolean reflectionFailed;

    @Inject(method = "tickServer", at = @At("HEAD"))
    private static void prospecting$tickServer(IMultiblockContext<ExcavatorLogic.State> context, CallbackInfo ci) {
        BlockEntity master = ExcavatorAccess.masterOf(context);
        ExcavatorStats stats = master == null
                ? ExcavatorStats.EMPTY
                : ExcavatorStats.of(ExcavatorUpgradesHolder.get(master));
        CURRENT_STATS.set(stats);

        // 能量容量与接收速率按耗电倍率同步放大
        try {
            Object state = context.getState();
            if (state == null) {
                return;
            }
            if (energyField == null && !reflectionFailed) {
                initReflection();
            }
            if (energyField == null) {
                return;
            }
            Object energy = energyField.get(state);
            if (!(energy instanceof EnergyStorage)) {
                return;
            }
            long capacity = Math.round(BASE_CAPACITY * stats.energyCostMultiplier());
            int newCapacity = (int) Math.min(Integer.MAX_VALUE, capacity);
            // 倍率没变就不重复写：避免每 tick 对每台挖掘机做无意义的反射写入
            Integer last = LAST_CAPACITY.get(state);
            if (last == null || last != newCapacity) {
                capacityField.setInt(energy, newCapacity);
                receiveField.setInt(energy, newCapacity);
                LAST_CAPACITY.put(state, newCapacity);
            }
        } catch (Throwable ignored) {
            // 反射失败静默：不影响矿机本身运行
        }
    }

    @Inject(method = "tickServer", at = @At("RETURN"))
    private static void prospecting$clearTick(IMultiblockContext<ExcavatorLogic.State> context, CallbackInfo ci) {
        CURRENT_STATS.remove();
    }

    /**
     * 耗电：原版每 tick 4096 Flux × 等级倍率。
     *
     * <p>坑：{@code tickServer} 先用 {@code extractEnergy(consumption, true)} 模拟一次，
     * 再拿返回值与原版 {@code consumption}（4096）比较，不足就停机。倍率放大后如果直接把
     * 放大值交给模拟，能量在 4096~cost 之间时会被误判为「够用」，结果机器白跑、电没扣满。
     * 所以模拟失败时把返回值压到 {@code amount - 1}，让原版判定逻辑正确停机。
     */
    @Redirect(method = "tickServer", require = 0,
            at = @At(value = "INVOKE",
                    target = "Lblusunrize/immersiveengineering/api/energy/MutableEnergyStorage;extractEnergy(IZ)I"))
    private static int prospecting$energyCost(blusunrize.immersiveengineering.api.energy.MutableEnergyStorage storage,
                                              int amount, boolean simulate) {
        ExcavatorStats stats = CURRENT_STATS.get();
        if (stats == null || stats.energyCostMultiplier() == 1.0) {
            return storage.extractEnergy(amount, simulate);
        }
        int cost = (int) Math.min(Integer.MAX_VALUE, Math.round(amount * stats.energyCostMultiplier()));
        int extracted = storage.extractEnergy(cost, simulate);
        if (simulate && extracted < cost) {
            return Math.min(extracted, amount - 1);
        }
        return extracted;
    }

    /**
     * 产量：**原版单次 1 个 × 插件单次产量**。
     *
     * <p>字节码已确认：{@code fillBucket} 每次只填 1 个桶、1 个物品，
     * 由 {@code tickServer} 在 45° 窗口里调用一次（不在 8 桶循环内）。
     * 所以这里直接把这个桶的数量乘以等级产量：
     * I 级 2 个、II 级 4 个、III 级 8 个、IV 级 16 个（对应 0.89 / 1.78 / 3.56 / 7.11 个每秒）。
     */
    @Inject(method = "fillBucket", at = @At("RETURN"))
    private static void prospecting$applyOutput(MineralVein vein, MineralMix mix, BlockPos pos,
                                                BucketWheelLogic.State state, int bucket,
                                                IMultiblockLevel level, CallbackInfoReturnable<Boolean> cir) {
        if (!cir.getReturnValue()) {
            return;
        }
        ExcavatorStats stats = CURRENT_STATS.get();
        if (stats == null || stats.outputPerDig() <= 1) {
            return;
        }
        ItemStack stack = state.digStacks.get(bucket);
        if (!stack.isEmpty()) {
            // 固定成「单次窗口产量」，不再乘 stack.getCount()：
            // 窗口内 fillBucket 可能被多次调用，乘法会指数放大（实测 tier I 一次窗口能滚到几十个）
            int target = Math.min(stack.getMaxStackSize(), stats.outputPerDig());
            stack.setCount(target);
        }
    }

    private static void initReflection() {
        try {
            energyField = ExcavatorLogic.State.class.getDeclaredField("energy");
            energyField.setAccessible(true);
            capacityField = EnergyStorage.class.getDeclaredField("capacity");
            capacityField.setAccessible(true);
            receiveField = EnergyStorage.class.getDeclaredField("maxReceive");
            receiveField.setAccessible(true);
        } catch (Throwable t) {
            reflectionFailed = true;
            energyField = null;
        }
    }
}
