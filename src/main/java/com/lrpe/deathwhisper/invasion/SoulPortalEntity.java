package com.lrpe.deathwhisper.invasion;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.PushReaction;

/**
 * 系统 B 的小传送门（纯动画版）：亡灵傀儡取魂时在其位置生成的临时能量体，
 * 无碰撞、不写入存档、自带固定寿命，到时自动消散，不改变任何地形方块。
 *
 * <p>服务端 {@link #tick} 在外层持续生成烟雾与灵魂粒子；可见的旋转能量漩涡由
 * 客户端 {@link SoulPortalRenderer} 渲染。玩家无法、也无需摧毁它——
 * 干预手段统一为在傀儡完成击杀前将其击杀。
 */
public class SoulPortalEntity extends Entity {

    /** 能量体默认寿命（tick）：2 秒。 */
    public static final int LIFETIME = 40;

    /** 同步给客户端的寿命数据，保证客户端按真实寿命播放淡入/淡出动画。 */
    private static final EntityDataAccessor<Integer> DATA_LIFETIME =
            SynchedEntityData.defineId(SoulPortalEntity.class, EntityDataSerializers.INT);

    public SoulPortalEntity(EntityType<?> type, Level level) {
        super(type, level);
        this.noPhysics = true;
        this.noCulling = true;
    }

    public SoulPortalEntity(EntityType<?> type, Level level, double x, double y, double z) {
        this(type, level);
        this.setPos(x, y, z);
    }

    public int getLifetime() {
        return this.entityData.get(DATA_LIFETIME);
    }

    public void setLifetime(int lifetime) {
        this.entityData.set(DATA_LIFETIME, lifetime);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level() instanceof ServerLevel serverLevel) {
            // 外层烟雾
            serverLevel.sendParticles(
                    ParticleTypes.SMOKE,
                    this.getX(), this.getY() + 0.35, this.getZ(),
                    1, 0.35, 0.25, 0.35, 0.01);
            // 周期性灵魂粒子（魂紫）
            if (this.tickCount % 3 == 0) {
                serverLevel.sendParticles(
                        ParticleTypes.PORTAL,
                        this.getX(), this.getY() + 0.45, this.getZ(),
                        2, 0.3, 0.3, 0.3, 0.02);
            }
            if (this.tickCount >= this.getLifetime()) {
                this.discard();
            }
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(DATA_LIFETIME, LIFETIME);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        // 不持久化，留空
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        // 不持久化，留空
    }

    /** 临时特效不写入存档，避免区块保存后残留。 */
    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    /** 不可被选取/攻击。 */
    @Override
    public boolean isPickable() {
        return false;
    }
}
