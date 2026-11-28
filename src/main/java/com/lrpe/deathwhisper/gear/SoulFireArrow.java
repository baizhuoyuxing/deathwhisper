package com.lrpe.deathwhisper.gear;

import com.lrpe.deathwhisper.effect.ProtoEffects;
import com.lrpe.deathwhisper.effect.SoulFireEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;

/**
 * 游魂箭实体：皮囊仍是原版箭，只是命中生物时额外挂一层「魂火」。
 *
 * <p>不改伤害、不改飞行的手感，只加状态，所以和原版箭混用不会有违和感。
 */
public class SoulFireArrow extends Arrow {

    /** 由实体类型反序列化时使用。 */
    public SoulFireArrow(EntityType<? extends SoulFireArrow> type, Level level) {
        super(type, level);
    }

    /** 由弓/弩发射时使用，{@code ammo} 决定落地后能捡回什么。 */
    public SoulFireArrow(Level level, LivingEntity shooter, ItemStack ammo, ItemStack weapon) {
        super(level, shooter, ammo, weapon);
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);

        // 只在服务端挂状态，客户端只负责显示
        if (this.level().isClientSide()) {
            return;
        }
        Entity target = result.getEntity();
        if (target instanceof LivingEntity living) {
            living.addEffect(new MobEffectInstance(
                    ProtoEffects.SOUL_FIRE,
                    SoulFireEffect.DEFAULT_DURATION,
                    0));
        }
    }
}
