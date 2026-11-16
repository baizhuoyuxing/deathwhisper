package com.lrpe.magiccloak.integration;

import net.minecraft.world.item.ItemStack;
import top.theillusivec4.curios.api.type.capability.ICurio;

/**
 * 魔法披风的 Curios 行为实现（仅在 Curios 加载时由 {@link CuriosIntegration} 引用）。
 *
 * <p>仅提供 Curios 物品能力骨架；增益的施加与移除统一由
 * {@link com.lrpe.magiccloak.event.CloakEffectHandler} 处理，
 * 以便与原版胸甲槽共用同一套逻辑、避免重复或冲突。
 */
public class MagicCloakCurio implements ICurio {
    private final ItemStack stack;

    public MagicCloakCurio(ItemStack stack) {
        this.stack = stack;
    }

    @Override
    public ItemStack getStack() {
        return stack;
    }
}
