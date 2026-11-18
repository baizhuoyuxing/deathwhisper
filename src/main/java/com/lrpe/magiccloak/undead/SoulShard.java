package com.lrpe.magiccloak.undead;

import com.lrpe.magiccloak.proto.ProtoEntities;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ThrowableProjectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;

/**
 * 游魂射手投掷的「灵魂碎片」：小型抛物线投掷物，命中造成伤害并附加短暂减速。
 *
 * <p>继承 {@link ThrowableProjectile} 复用其飞行、重力与命中判定；不依赖物品承载，
 * 故提供空的同步数据定义。外观为自定义小立方体，由 {@link SoulShardRenderer} 渲染。
 */
public class SoulShard extends ThrowableProjectile {

    /** 命中直接伤害。 */
    public static final float DAMAGE = 4.0F;

    /** 命中后减速持续时间（tick）：3 秒。 */
    public static final int SLOW_DURATION = 60;

    public SoulShard(EntityType<? extends SoulShard> type, Level level) {
        super(type, level);
    }

    public SoulShard(Level level, LivingEntity shooter) {
        super(ProtoEntities.SOUL_SHARD.get(), shooter, level);
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        // 无额外同步字段
    }

    @Override
    protected void onHitEntity(EntityHitResult result) {
        super.onHitEntity(result);
        Entity target = result.getEntity();
        Entity owner = this.getOwner();
        if (target.hurt(this.damageSources().thrown(this, owner), DAMAGE)
                && target instanceof LivingEntity livingTarget) {
            livingTarget.addEffect(
                    new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, SLOW_DURATION, 0),
                    owner instanceof LivingEntity livingOwner ? livingOwner : null);
        }
    }

    @Override
    protected void onHit(HitResult result) {
        super.onHit(result);
        if (!this.level().isClientSide) {
            this.discard();
        }
    }

    /** 飞行时拖一串青蓝灵魂火粒子，视觉上就是一团魂火而不是一块碎石。 */
    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            for (int i = 0; i < 2; i++) {
                this.level().addParticle(
                        ParticleTypes.SOUL_FIRE_FLAME,
                        this.getX() + (this.random.nextDouble() - 0.5D) * 0.35D,
                        this.getY() + (this.random.nextDouble() - 0.5D) * 0.35D,
                        this.getZ() + (this.random.nextDouble() - 0.5D) * 0.35D,
                        0.0D, 0.0D, 0.0D);
            }
        }
    }
}
