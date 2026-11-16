package com.lrpe.magiccloak.item;

import com.lrpe.magiccloak.component.CloakBuff;
import com.lrpe.magiccloak.registry.ModDataComponents;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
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
 * 魔法披风。既可放入原版胸甲槽（{@link Equipable}），也可作为 Curios 背部饰品。
 * 穿戴时按其 {@link CloakBuff} 给穿戴者施加对应正面增益，卸下时移除。
 * 增益的统一 tick 处理见 CloakEffectHandler，Curios 行为见 MagicCloakCurio。
 */
public class MagicCloakItem extends Item implements Equipable {
    public MagicCloakItem(Properties properties) {
        super(properties);
    }

    /**
     * 右键手持披风时直接交换到原版胸甲槽。
     */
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

            // 风味故事：统一世界观引子 + 该效果专属短句
            ResourceLocation effectId = BuiltInRegistries.MOB_EFFECT.getKey(buff.effect().value());
            tooltip.add(Component.empty());
            tooltip.add(Component.translatable("lore.magiccloak.intro")
                    .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
            tooltip.add(Component.translatable("lore.magiccloak." + effectId.getPath())
                    .withStyle(ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
        } else {
            tooltip.add(Component.translatable("tooltip.magiccloak.empty")
                    .withStyle(ChatFormatting.GRAY));
        }
    }
}
