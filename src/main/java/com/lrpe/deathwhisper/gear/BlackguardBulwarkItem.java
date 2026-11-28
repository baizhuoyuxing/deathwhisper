package com.lrpe.deathwhisper.gear;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.proto.ProtoItems;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.List;

/**
 * 殓骸黑盾：沿用原版盾牌的举盾动作、格挡角度和物品展示变换。
 *
 * <p>普通免伤与完美窗口反击在 {@link BulwarkBlockEvents} 中判定；
 * 客户端盾牌模型/贴图由 {@code BulwarkShieldClientExtensions} 注册。
 */
public class BlackguardBulwarkItem extends ShieldItem {

    public static final int DURABILITY = 620;
    public static final int PERFECT_WINDOW_TICKS = 10;
    public static final int PERFECT_COOLDOWN_TICKS = 100;

    private static final ResourceLocation KNOCKBACK_ID =
            ResourceLocation.fromNamespaceAndPath(Deathwhisper.MODID, "bulwark_knockback_resist");

    public BlackguardBulwarkItem(Properties properties) {
        super(properties.durability(DURABILITY).attributes(buildAttributes()));
    }

    private static ItemAttributeModifiers buildAttributes() {
        return ItemAttributeModifiers.builder()
                .add(Attributes.KNOCKBACK_RESISTANCE,
                        new AttributeModifier(KNOCKBACK_ID, 0.25D, AttributeModifier.Operation.ADD_VALUE),
                        net.minecraft.world.entity.EquipmentSlotGroup.HAND)
                .build();
    }

    @Override
    public boolean isValidRepairItem(ItemStack toRepair, ItemStack repair) {
        return Ingredient.of(ProtoItems.BLACKGUARD_FRAGMENT.get()).test(repair)
                || super.isValidRepairItem(toRepair, repair);
    }

    public EquipmentSlot getUsedSlot(LivingEntity entity) {
        return entity.getUsedItemHand() == net.minecraft.world.InteractionHand.OFF_HAND
                ? EquipmentSlot.OFFHAND : EquipmentSlot.MAINHAND;
    }

    /** 格挡特效说明。 */
    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.deathwhisper.blackguard_bulwark.desc_block")
                .withStyle(ChatFormatting.DARK_GREEN));
        tooltip.add(Component.translatable("item.deathwhisper.blackguard_bulwark.desc_perfect")
                .withStyle(ChatFormatting.DARK_PURPLE));
    }
}
