package com.lrpe.magiccloak.item;

import com.lrpe.magiccloak.component.CloakBuff;
import com.lrpe.magiccloak.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/**
 * 魔石：携带一种正面增益及其能量等级（1~4），是合成魔法披风的核心材料。
 */
public class MagicStoneItem extends Item {
    public MagicStoneItem(Properties properties) {
        super(properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        CloakBuff buff = stack.get(ModDataComponents.CLOAK_BUFF.get());
        if (buff != null) {
            tooltip.add(Component.translatable("tooltip.magiccloak.effect",
                    buff.effect().value().getDisplayName()).withStyle(ChatFormatting.BLUE));
            tooltip.add(Component.translatable("tooltip.magiccloak.energy", buff.level())
                    .withStyle(ChatFormatting.GOLD));
        } else {
            tooltip.add(Component.translatable("tooltip.magiccloak.empty")
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
