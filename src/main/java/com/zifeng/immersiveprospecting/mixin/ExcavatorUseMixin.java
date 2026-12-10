package com.zifeng.immersiveprospecting.mixin;

import blusunrize.immersiveengineering.api.multiblocks.blocks.logic.IMultiblockBE;
import blusunrize.immersiveengineering.api.multiblocks.blocks.registry.MultiblockPartBlock;
import blusunrize.immersiveengineering.common.blocks.multiblocks.logic.ExcavatorLogic;
import com.zifeng.immersiveprospecting.ImmersiveProspectingMod;
import com.zifeng.immersiveprospecting.menu.ExcavatorUpgradeMenu;
import com.zifeng.immersiveprospecting.upgrade.ExcavatorAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 【模块 G-1：交互】空手右键斗轮采矿机 → 打开「组件与增幅」。
 *
 * <p>主方块位置一律走 {@link ExcavatorAccess#masterPos}，不在各处重复计算
 * （{@code getAbsoluteOrigin()} 是结构原点，那里的方块实体是 Dummy）。
 * 手持其它物品时不拦截，保留 IE 的扳手拆解等交互。
 */
@Mixin(MultiblockPartBlock.class)
public class ExcavatorUseMixin {

    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void prospecting$openMenu(ItemStack stack, BlockState state, Level level, BlockPos pos,
                                      Player player, InteractionHand hand, BlockHitResult hit,
                                      CallbackInfoReturnable<ItemInteractionResult> cir) {
        if (level.isClientSide || !stack.isEmpty()) {
            return;
        }
        BlockEntity clicked = level.getBlockEntity(pos);
        if (!(clicked instanceof IMultiblockBE<?> multiblock)) {
            return;
        }
        if (!(multiblock.getHelper().getState() instanceof ExcavatorLogic.State)) {
            return;
        }
        if (!(player instanceof ServerPlayer serverPlayer)) {
            return;
        }

        BlockPos masterPos = ExcavatorAccess.masterPos(multiblock.getHelper().getContext().getLevel());
        BlockEntity master = level.getBlockEntity(masterPos);
        if (!ExcavatorAccess.isExcavator(master)) {
            return;
        }

        serverPlayer.openMenu(new SimpleMenuProvider(
                        (id, inventory, p) -> ExcavatorUpgradeMenu.serverMenu(
                                ImmersiveProspectingMod.EXCAVATOR_MENU.get(), id, inventory, master),
                        Component.translatable("screen.immersiveprospecting.excavator_upgrades")),
                buf -> buf.writeBlockPos(masterPos));
        cir.setReturnValue(ItemInteractionResult.SUCCESS);
    }
}
