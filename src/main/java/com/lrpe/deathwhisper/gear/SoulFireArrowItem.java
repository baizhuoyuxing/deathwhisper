package com.lrpe.deathwhisper.gear;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ArrowItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 「游魂箭」物品：外观与用法同原版箭，但发射出来的是 {@link SoulFireArrow}。
 *
 * <p>能不能被弓用，卡在两件事上：
 * <ul>
 *   <li><b>必须进 {@code minecraft:arrows} 物品标签</b>。弓的弹药谓词是
 *       {@code ProjectileWeaponItem.ARROW_ONLY = stack.is(ItemTags.ARROWS)}，
 *       不在这个标签里的物品根本扫不到，表现就是"拉弓拉不动"。
 *       对应文件：{@code data/minecraft/tags/item/arrows.json}。</li>
 *   <li>必须是 {@link ArrowItem} 的子类并覆盖 {@link #createArrow}。
 *       {@code ProjectileWeaponItem.createProjectile} 里是
 *       {@code ammo.getItem() instanceof ArrowItem ? ... : Items.ARROW}，
 *       拿到 ArrowItem 后直接调它的 {@code createArrow}，所以继承 + 覆盖就够了。</li>
 * </ul>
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
