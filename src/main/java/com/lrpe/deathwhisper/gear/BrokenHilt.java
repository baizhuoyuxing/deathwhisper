package com.lrpe.deathwhisper.gear;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * 破碎剑柄：重铸四凝之剑的基础部件，由四个下界合金锭合成。
 *
 * <p>与风林火山四核心一同在铸剑工艺站铸成四凝之剑。
 */
public class BrokenHilt extends Item {
    public BrokenHilt(Properties properties) {
        super(properties);
    }

    /** 承载断剑的过往，分三行显示为紫色斜体；留空的键不再占位。 */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String base = "item.deathwhisper.broken_hilt.story.";
        for (int i = 1; i <= 3; i++) {
            Component line = Component.translatable(base + i)
                    .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC);
            if (!line.getString().isBlank()) {
                tooltip.add(line);
            }
        }
    }
}
