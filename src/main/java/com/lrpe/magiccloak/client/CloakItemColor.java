package com.lrpe.magiccloak.client;

import com.lrpe.magiccloak.component.CloakBuff;
import com.lrpe.magiccloak.item.CloakModels;
import com.lrpe.magiccloak.registry.ModDataComponents;
import net.minecraft.client.color.item.ItemColor;
import net.minecraft.world.item.ItemStack;

/**
 * 通用魔石 / 披风的物品颜色器：把灰度模板按 {@link CloakBuff} 效果动态染色。
 *
 * <p>颜色取效果自身的 {@link net.minecraft.world.effect.MobEffect#getColor()}，
 * 再按能量等级混白；无组件时返回白色，使灰度模板保持原样。
 */
public class CloakItemColor implements ItemColor {
    @Override
    public int getColor(ItemStack stack, int tintIndex) {
        CloakBuff buff = stack.get(ModDataComponents.CLOAK_BUFF.get());
        if (buff == null) {
            return 0xFFFFFF;
        }
        return CloakModels.getDynamicColor(buff.effect(), buff.level());
    }
}
