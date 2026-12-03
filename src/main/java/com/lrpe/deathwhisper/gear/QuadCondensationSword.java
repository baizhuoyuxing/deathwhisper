package com.lrpe.deathwhisper.gear;

import com.lrpe.deathwhisper.Deathwhisper;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.block.Block;

/**
 * 四凝之剑：四法师遗力铸成的终极武器，系统 C 的核心物品。
 *
 * <p>基础属性（已确认）：攻击伤害 9、攻击速度 1.6（即攻速修饰符 -2.4），终极偏强。
 * 风林火山四元素能力由 {@link QuadSwordAbilityEvents} 承载：
 * 风（正面效果等级 +1）、林（二段跳）、火（攻击火焰附加）、山（击退抗性）。
 * 同时它是唯一能对亡灵法师 Boss 造成有效伤害的武器。
 */
public class QuadCondensationSword extends SwordItem {
    /** 四凝之剑专属材质：耐久/附魔性略高于下界合金，挖掘与伤害bonus对齐下界合金。 */
    public static final Tier TIER = new Tier() {
        @Override
        public int getUses() {
            return 2200;
        }

        @Override
        public float getSpeed() {
            return 9.0F;
        }

        @Override
        public float getAttackDamageBonus() {
            return 4.0F;
        }

        @Override
        public TagKey<Block> getIncorrectBlocksForDrops() {
            return BlockTags.INCORRECT_FOR_NETHERITE_TOOL;
        }

        @Override
        public int getEnchantmentValue() {
            return 18;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.of(Items.NETHERITE_INGOT);
        }
    };

    /** 剑的额外伤害参数：4(参数) + 4(材质bonus) + 1(玩家基础) = 显示攻击伤害 9。 */
    public static final int ATTACK_DAMAGE = 4;
    /** 攻速修饰符：基础 4.0 + (-2.4) = 实际攻速 1.6。 */
    public static final float ATTACK_SPEED_MODIFIER = -2.4F;
    /** 山能力：手持时击退抗性 +0.6。 */
    public static final double KNOCKBACK_RESISTANCE_BONUS = 0.6;
    public static final ResourceLocation KNOCKBACK_RESISTANCE_ID =
            ResourceLocation.fromNamespaceAndPath(Deathwhisper.MODID, "sword_knockback_resistance");

    public QuadCondensationSword(Properties properties) {
        super(TIER, properties.attributes(buildAttributes()));
    }

    /** 伤害/攻速沿用标准剑属性，额外加入山的击退抗性修饰符。 */
    private static ItemAttributeModifiers buildAttributes() {
        ItemAttributeModifiers base = SwordItem.createAttributes(TIER, ATTACK_DAMAGE, ATTACK_SPEED_MODIFIER);
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(BASE_ATTACK_DAMAGE_ID,
                                (double) ATTACK_DAMAGE + TIER.getAttackDamageBonus(),
                                AttributeModifier.Operation.ADD_VALUE),
                        net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(BASE_ATTACK_SPEED_ID, (double) ATTACK_SPEED_MODIFIER,
                                AttributeModifier.Operation.ADD_VALUE),
                        net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND)
                .add(Attributes.KNOCKBACK_RESISTANCE,
                        new AttributeModifier(KNOCKBACK_RESISTANCE_ID, KNOCKBACK_RESISTANCE_BONUS,
                                AttributeModifier.Operation.ADD_VALUE),
                        net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND)
                .build();
    }

    /** 四法师遗志重聚于此剑，分三行显示为紫色斜体；留空的键不再占位。 */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String base = "item.deathwhisper.quad_condensation_sword.story.";
        for (int i = 1; i <= 3; i++) {
            Component line = Component.translatable(base + i)
                    .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC);
            if (!line.getString().isBlank()) {
                tooltip.add(line);
            }
        }
    }
}
