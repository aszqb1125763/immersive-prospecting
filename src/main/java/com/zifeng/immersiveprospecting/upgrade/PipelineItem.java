package com.zifeng.immersiveprospecting.upgrade;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * 【模块：流水线中间物】只能在 IE 机器里生产、用于下一级插件组装的中间件。
 *
 * <p>存在的意义：把「产出升级」从工作台直出改成真正的机器链条，
 * 让每一级都必须先把对应的 IE 机器建好、通电、跑起来。</p>
 *
 * <pre>
 * 粗制机架      合金炉（铁 + 镍）
 * 探矿核心      金属压模（铁板模具）
 * 伺服驱动      金属压模（齿轮模具）
 * 通量矩阵      灌装机（红石酸蚀刻）
 * 量子核心      电弧炉（银锭添加剂）
 * 稳定量子核心  灌装机（生物柴油稳定）
 * </pre>
 */
public class PipelineItem extends Item {

    private final String descriptionKey;

    public PipelineItem(String descriptionKey, Properties properties) {
        super(properties);
        this.descriptionKey = descriptionKey;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip,
                                TooltipFlag flag) {
        tooltip.add(Component.translatable(descriptionKey).withStyle(ChatFormatting.GRAY));
    }
}
