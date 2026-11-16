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
 * 通用魔石：可承载任意模组的有益药水效果（不局限于原版 12 增益）。
 *
 * <p>外观采用灰度模板，由客户端 ItemColor 按 {@link CloakBuff} 效果的
 * 自带颜色动态着色，因此无需为每个模组效果预烘焙纹理。
 */
public class GenericMagicStoneItem extends Item {
    public GenericMagicStoneItem(Properties properties) {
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
            tooltip.add(Component.translatable("tooltip.magiccloak.generic")
                    .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        } else {
            tooltip.add(Component.translatable("tooltip.magiccloak.empty")
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
