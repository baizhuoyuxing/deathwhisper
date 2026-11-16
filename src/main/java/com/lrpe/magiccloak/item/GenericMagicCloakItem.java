package com.lrpe.magiccloak.item;

import com.lrpe.magiccloak.component.CloakBuff;
import com.lrpe.magiccloak.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * 通用魔法披风：可承载任意模组的有益药水效果，既可放入原版胸甲槽（{@link Equipable}），
 * 也可作为 Curios 背部饰品。
 *
 * <p>物品外观采用灰度模板，由客户端 ItemColor 按 {@link CloakBuff} 效果动态着色；
 * 穿戴在身上的实体披风由渲染层做顶点动态染色。
 */
public class GenericMagicCloakItem extends Item implements Equipable {
    public GenericMagicCloakItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return this.swapWithEquipmentSlot(this, level, player, hand);
    }

    @Override
    public EquipmentSlot getEquipmentSlot() {
        return EquipmentSlot.CHEST;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        CloakBuff buff = stack.get(ModDataComponents.CLOAK_BUFF.get());
        if (buff != null) {
            tooltip.add(Component.translatable("tooltip.magiccloak.cloak_effect",
                    buff.effect().value().getDisplayName(), buff.level())
                    .withStyle(ChatFormatting.LIGHT_PURPLE));
            tooltip.add(Component.translatable("tooltip.magiccloak.equip_slots")
                    .withStyle(ChatFormatting.GRAY));
            tooltip.add(Component.translatable("tooltip.magiccloak.generic")
                    .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
            tooltip.add(Component.empty());
            tooltip.add(Component.translatable("lore.magiccloak.intro")
                    .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
        } else {
            tooltip.add(Component.translatable("tooltip.magiccloak.empty")
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
