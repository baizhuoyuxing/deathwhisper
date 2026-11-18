package com.lrpe.magiccloak.gear;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 「游魂箭」物品：外观与用法同原版箭，但发射出来的是 {@link SoulFireArrow}。
 *
 * <p>{@code ArrowItem} 在 NeoForge 下已经实现 {@code IArrowItem}，
 * 弓与弩会调 {@link #createArrow} 拿实体，所以这里只需要换一个投射物。
 */
public class SoulFireArrowItem extends ArrowItem {

    public SoulFireArrowItem(Properties properties) {
        super(properties);
    }

    @Override
    public AbstractArrow createArrow(Level level, ItemStack ammo, LivingEntity shooter, ItemStack weapon) {
        return new SoulFireArrow(level, shooter, ammo.copyWithCount(1), weapon);
    }
}
