package com.lrpe.magiccloak.recipe;

import com.lrpe.magiccloak.component.CloakBuff;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;

import java.util.List;
import java.util.Map;

/**
 * 合成系统的集中规则：允许的正面增益白名单、矿石能量等级、药水增益提取。
 */
public final class BuffDefinitions {
    private BuffDefinitions() {
    }

    /**
     * 允许的 12 种原版正面增益（精确白名单，自动排除一切负面与瞬时治疗类）。
     */
    public static final List<Holder<MobEffect>> ALLOWED_BUFFS = List.of(
            MobEffects.MOVEMENT_SPEED,    // 速度
            MobEffects.DAMAGE_BOOST,      // 力量
            MobEffects.DAMAGE_RESISTANCE, // 抗性
            MobEffects.FIRE_RESISTANCE,   // 抗火
            MobEffects.NIGHT_VISION,      // 夜视
            MobEffects.REGENERATION,      // 生命恢复
            MobEffects.JUMP,              // 跳跃
            MobEffects.WATER_BREATHING,   // 水下呼吸
            MobEffects.INVISIBILITY,      // 隐身
            MobEffects.LUCK,              // 幸运
            MobEffects.SATURATION,        // 饱和
            MobEffects.DIG_SPEED          // 急迫
    );

    /**
     * 工作台第一行第二格方块 -> 能量等级（圆石为基准 L1）。
     * 普通矿石与深板岩矿石同等级。
     */
    private static final Map<Block, Integer> ENERGY_BY_BLOCK = Map.ofEntries(
            Map.entry(Blocks.COBBLESTONE, 1),
            Map.entry(Blocks.IRON_ORE, 2),
            Map.entry(Blocks.DEEPSLATE_IRON_ORE, 2),
            Map.entry(Blocks.COPPER_ORE, 2),
            Map.entry(Blocks.DEEPSLATE_COPPER_ORE, 2),
            Map.entry(Blocks.GOLD_ORE, 3),
            Map.entry(Blocks.DEEPSLATE_GOLD_ORE, 3),
            Map.entry(Blocks.REDSTONE_ORE, 3),
            Map.entry(Blocks.DEEPSLATE_REDSTONE_ORE, 3),
            Map.entry(Blocks.DIAMOND_ORE, 4),
            Map.entry(Blocks.DEEPSLATE_DIAMOND_ORE, 4),
            Map.entry(Blocks.EMERALD_ORE, 4),
            Map.entry(Blocks.DEEPSLATE_EMERALD_ORE, 4)
    );

    public static boolean isAllowed(Holder<MobEffect> effect) {
        for (Holder<MobEffect> allowed : ALLOWED_BUFFS) {
            ResourceLocation key = BuiltInRegistries.MOB_EFFECT.getKey(allowed.value());
            if (effect.is(key)) {
                return true;
            }
        }
        return false;
    }

    /**
     * 从药水物品提取第一个白名单内的正面增益；无有效增益返回 null。
     */
    public static Holder<MobEffect> extractBuff(ItemStack potionStack) {
        PotionContents contents = potionStack.get(DataComponents.POTION_CONTENTS);
        if (contents == null || !contents.hasEffects()) {
            return null;
        }
        for (MobEffectInstance instance : contents.getAllEffects()) {
            Holder<MobEffect> effect = instance.getEffect();
            if (isAllowed(effect)) {
                return effect;
            }
        }
        return null;
    }

    /**
     * 从药水提取第一个有益效果（{@link MobEffect#isBeneficial()}），
     * 兼容任意模组新增的有益药水；无有益效果返回 null。
     */
    public static Holder<MobEffect> extractBeneficial(ItemStack potionStack) {
        PotionContents contents = potionStack.get(DataComponents.POTION_CONTENTS);
        if (contents == null || !contents.hasEffects()) {
            return null;
        }
        for (MobEffectInstance instance : contents.getAllEffects()) {
            Holder<MobEffect> effect = instance.getEffect();
            if (effect.value().isBeneficial()) {
                return effect;
            }
        }
        return null;
    }

    /**
     * 返回指定方块对应的能量等级；非能量方块返回 -1。
     */
    public static int energyOf(ItemStack stack) {
        Block block = Block.byItem(stack.getItem());
        return ENERGY_BY_BLOCK.getOrDefault(block, -1);
    }

    /**
     * 构建增益数据对象。
     */
    public static CloakBuff createCloakBuff(Holder<MobEffect> effect, int level) {
        return new CloakBuff(effect, level);
    }
}
