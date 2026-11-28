package com.lrpe.deathwhisper.undead;

import com.lrpe.deathwhisper.invasion.LegionAlliance;
import com.lrpe.deathwhisper.invasion.LegionGoals;
import com.lrpe.deathwhisper.proto.ProtoItems;
import com.lrpe.deathwhisper.proto.ProtoSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 普通怪「游魂射手」：骷髅式人形亡灵，远程投掷 {@link SoulShard}。
 *
 * <p>攻击不是立刻出手：命中目标后先进入 1 秒的「抬手蓄力」（仿唤魔者施法），
 * 这段时间原地站定、双手高举，模型据此播放抬手动作，蓄力结束才把魂火掷出去。
 *
 * <p>蓄力剩余 tick 通过 {@link SynchedEntityData} 同步到客户端，否则客机看不到引入动作。
 */
public class WraithArcher extends Monster implements RangedAttackMob {

    /** 整套射击动画时长（tick）：作者 shoot 片段长 3.0 秒。 */
    public static final int CAST_DURATION = 60;

    /** 撒弦出手点（从起手经过的 tick）：shoot 关键帧在 2.3~2.37 秒撒弦。 */
    public static final int RELEASE_AT_TICK = 47;

    /** 同步给客户端的剩余蓄力 tick，供模型驱动抬手动画。 */
    private static final EntityDataAccessor<Integer> DATA_CAST_TICKS =
            SynchedEntityData.defineId(WraithArcher.class, EntityDataSerializers.INT);

    /** 蓄力期间锁定的目标；到撒弦点才真正射出。 */
    private LivingEntity pendingTarget;

    /** 本次射击是否已经在撒弦点出手，避免重复生成投射物。 */
    private boolean shotFired;

    public WraithArcher(EntityType<? extends WraithArcher> type, Level level) {
        super(type, level);
    }

    /** 游魂射手属性：中等血量、标准移速、较大索敌范围；近战伤害较低，主要靠投射物。 */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 20.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    /** 击杀奖励经验：固定 6 点。{@code getExperienceReward} 为 final，只能覆盖底层。 */
    @Override
    protected int getBaseExperienceReward() {
        return 6;
    }

    /** 专属待机声：空灵呼哨。 */
    @Override
    protected SoundEvent getAmbientSound() {
        return ProtoSounds.ARCHER_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ProtoSounds.ARCHER_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ProtoSounds.ARCHER_DEATH.get();
    }

    /** 声量压到一半，成排时不再像一支乐队。 */
    @Override
    protected float getSoundVolume() {
        return 0.5F;
    }

    /** 待机声间隔拉到 30 秒。 */
    @Override
    public int getAmbientSoundInterval() {
        return 600;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_CAST_TICKS, 0);
    }

    /** 剩余蓄力 tick，0 表示未在蓄力。 */
    public int getCastTicks() {
        return this.entityData.get(DATA_CAST_TICKS);
    }

    public boolean isCasting() {
        return this.getCastTicks() > 0;
    }

    /**
     * 死亡掉落：必掉「游魂之火」。
     *
     * <p>数量按 1 / 2 / 3 个以 40 / 40 / 20 的权重分布：掷 0~1 的随机数，
     * 落在前 20% 掉 3 个，接下来 40%（0.20~0.60）掉 2 个，剩余 40% 掉 1 个。
     * 用 {@code dropCustomDeathLoot} 而不是战利品表，是因为 1.21 里
     * {@code Mob.getLootTable()} 为 final、{@code EntityType.Builder} 又没有
     * {@code lootTable()} 入口，手动控制在概率上也更直观。
     */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);

        float roll = this.getRandom().nextFloat();
        int count = roll < 0.20F ? 3 : (roll < 0.60F ? 2 : 1);
        this.spawnAtLocation(new ItemStack(ProtoItems.SOUL_FLAME.get(), count));
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        // 远程：移动速度 1.0、攻击间隔 20 tick、射程 15 格
        this.goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0, 20, 15.0F));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));

        // 与亡灵傀儡、黑铠殓骸绑定同一套攻击目标 AI（猎杀任意活体，排除同军团）
        LegionGoals.addLegionTargets(this, this.targetSelector);
    }

    /** 不攻击同阵营盟友（亡灵傀儡、黑铠殓骸），被误伤也不还手。 */
    @Override
    public boolean canAttack(LivingEntity target) {
        return !LegionAlliance.isLegionAlly(this, target) && super.canAttack(target);
    }

    /**
     * 触发攻击：不在这里射，而是进入抬手蓄力并锁住目标。
     * 真正的出手在蓄力结束时的 {@link #releaseShard()}。
     */
    @Override
    public void performRangedAttack(LivingEntity target, float velocity) {
        if (this.isCasting()) {
            return;
        }
        this.entityData.set(DATA_CAST_TICKS, CAST_DURATION);
        this.pendingTarget = target;
        this.shotFired = false;
        this.getNavigation().stop();
        this.setTarget(target);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide || !this.isCasting()) {
            return;
        }
        // 射击动画期间站定，只保留朝向
        this.getNavigation().stop();
        int remain = this.getCastTicks() - 1;
        this.entityData.set(DATA_CAST_TICKS, remain);

        int elapsed = CAST_DURATION - remain;
        if (!this.shotFired && elapsed >= RELEASE_AT_TICK) {
            this.shotFired = true;
            this.releaseShard();
        }

        // 等作者收弓动作播完再结束状态
        if (remain <= 0) {
            this.pendingTarget = null;
            this.shotFired = false;
            this.entityData.set(DATA_CAST_TICKS, 0);
        }
    }

    /** 撒弦点向锁定目标掷出魂火；不打断剩余收弓动画。 */
    private void releaseShard() {
        LivingEntity target = this.pendingTarget;
        if (target == null || !target.isAlive()) {
            return;
        }

        SoulShard shard = new SoulShard(this.level(), this);
        double dx = target.getX() - this.getX();
        // 直指目标身体中心；魂火本身无重力，不再做抛物线抬升。
        double dy = target.getY(0.5) - shard.getY();
        double dz = target.getZ() - this.getZ();
        // 速度 1.6、散射 6.0
        shard.shoot(dx, dy, dz, 1.6F, 6.0F);
        this.playSound(SoundEvents.SKELETON_SHOOT, 0.55F,
                1.0F / (this.getRandom().nextFloat() * 0.4F + 0.8F));
        this.level().addFreshEntity(shard);
    }
}
