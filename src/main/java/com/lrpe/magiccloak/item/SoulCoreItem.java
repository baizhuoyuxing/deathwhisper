package com.lrpe.magiccloak.item;

import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * 风 / 林 / 火 / 山灵核心：魔石配方的关键材料，仅在掠夺者前哨站箱子中出现。
 *
 * <p>四个核心共用本类，通过构造时传入的 coreName（wind/forest/fire/mountain）
 * 区分 tooltip 效果说明与世界观故事。
 */
public class SoulCoreItem extends Item {
    private final String coreName;

    public SoulCoreItem(Properties properties, String coreName) {
        super(properties);
        this.coreName = coreName;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        tooltip.add(Component.translatable("tooltip.magiccloak.core." + coreName)
                .withStyle(ChatFormatting.AQUA));
        tooltip.add(Component.translatable("tooltip.magiccloak.core.source")
                .withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC));
        tooltip.add(Component.empty());
        tooltip.add(Component.translatable("lore.magiccloak.core." + coreName)
                .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
    }
}
