package com.zifeng.immersiveprospecting.upgrade;

import com.zifeng.immersiveprospecting.ImmersiveProspectingMod;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredHolder;

/**
 * 【模块：数据挂载】把 {@link ExcavatorUpgrades} 挂到方块实体上。
 *
 * <p>用 Attachment 而不是自己维护 Map：生命周期跟随方块，不会泄漏。
 * 注意 IE 的 {@code MultiblockBlockEntityMaster} 自带存档不含 Attachment，
 * 由 {@code ExcavatorPersistenceMixin} 负责把它抄进 NBT。
 */
public final class ExcavatorUpgradesHolder {

    private static DeferredHolder<AttachmentType<?>, AttachmentType<ExcavatorUpgrades>> holder;

    private ExcavatorUpgradesHolder() {
    }

    public static void register() {
        holder = ImmersiveProspectingMod.ATTACHMENTS.register(
                "excavator_upgrades",
                () -> AttachmentType.builder(ExcavatorUpgrades::new)
                        .serialize(ExcavatorUpgrades.CODEC)
                        .build());
    }

    /** 已存在则返回，不存在则创建并挂上 */
    public static ExcavatorUpgrades get(BlockEntity blockEntity) {
        if (blockEntity == null || holder == null) {
            return new ExcavatorUpgrades();
        }
        return blockEntity.getData(holder.get());
    }

    /** 写回并标脏 */
    public static void set(BlockEntity blockEntity, ExcavatorUpgrades data) {
        if (blockEntity == null || holder == null) {
            return;
        }
        blockEntity.setData(holder.get(), data);
        blockEntity.setChanged();
    }
}
