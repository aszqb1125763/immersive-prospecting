package com.zifeng.immersiveprospecting.mixin;

import blusunrize.immersiveengineering.api.multiblocks.blocks.registry.MultiblockBlockEntityMaster;
import com.mojang.logging.LogUtils;
import com.zifeng.immersiveprospecting.upgrade.ExcavatorAccess;
import com.zifeng.immersiveprospecting.upgrade.ExcavatorUpgrades;
import com.zifeng.immersiveprospecting.upgrade.ExcavatorUpgradesHolder;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.slf4j.Logger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 【模块：持久化】把插件数据写进 IE 多方块主方块的存档。
 *
 * <p>为什么必须补：{@code MultiblockBlockEntityMaster} 的 save/load 全部委托给 IE 的 helper，
 * <b>不处理 NeoForge 的 Attachment</b>。我们的数据就在 Attachment 里，不补这一段，
 * 退出世界重进后组件和增幅全丢。
 *
 * <p>做法：用我们自己的 {@link ExcavatorUpgrades#CODEC} 编解码，直接读写 NBT。
 */
@Mixin(MultiblockBlockEntityMaster.class)
public abstract class ExcavatorPersistenceMixin {

    @Unique
    private static final Logger PROSPECTING_LOGGER = LogUtils.getLogger();

    @Unique
    private static final String PROSPECTING_KEY = "ImmersiveProspectingUpgrades";

    @Unique
    private CompoundTag prospecting$pending;

    @Inject(method = "saveAdditional", at = @At("RETURN"))
    private void prospecting$save(CompoundTag tag, HolderLookup.Provider provider, CallbackInfo ci) {
        BlockEntity blockEntity = (BlockEntity) (Object) this;
        if (!ExcavatorAccess.isExcavator(blockEntity)) {
            return;
        }
        try {
            ExcavatorUpgrades data = ExcavatorUpgradesHolder.get(blockEntity);
            Tag encoded = ExcavatorUpgrades.CODEC.encodeStart(NbtOps.INSTANCE, data).result().orElse(null);
            if (encoded != null) {
                tag.put(PROSPECTING_KEY, encoded);
            }
        } catch (Throwable t) {
            PROSPECTING_LOGGER.warn("[immersiveprospecting] 保存插件数据失败", t);
        }
    }

    @Inject(method = "loadAdditional", at = @At("RETURN"))
    private void prospecting$read(CompoundTag tag, HolderLookup.Provider provider, CallbackInfo ci) {
        if (tag.contains(PROSPECTING_KEY)) {
            prospecting$pending = tag.getCompound(PROSPECTING_KEY).copy();
        }
    }

    /** 到 onLoad 才应用：此时方块实体已挂到世界，Attachment 就绪 */
    @Inject(method = "onLoad", at = @At("RETURN"))
    private void prospecting$apply(CallbackInfo ci) {
        if (prospecting$pending == null) {
            return;
        }
        BlockEntity blockEntity = (BlockEntity) (Object) this;
        if (!ExcavatorAccess.isExcavator(blockEntity)) {
            return;
        }
        try {
            ExcavatorUpgrades.CODEC.parse(NbtOps.INSTANCE, prospecting$pending)
                    .result()
                    .ifPresent(data -> ExcavatorUpgradesHolder.set(blockEntity, data));
            prospecting$pending = null;
        } catch (Throwable t) {
            PROSPECTING_LOGGER.warn("[immersiveprospecting] 恢复插件数据失败", t);
        }
    }
}
