package com.lrpe.deathwhisper.undead;

import com.lrpe.deathwhisper.invasion.LegionAlliance;
import com.lrpe.deathwhisper.invasion.LegionGoals;
import com.lrpe.deathwhisper.proto.ProtoItems;
import com.lrpe.deathwhisper.proto.ProtoSounds;
import net.minecraft.network.syncher.EntityDataAccessor;import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 精英怪「黑铠殓骸」：铁傀儡式粗壮重甲亡灵，高血量、厚甲、高击退抗性的近战坦克。
 *
 * <p>移动缓慢但几乎不被击退，近战重击伤害高；体型明显大于普通怪。本阶段只做实体与
 * 刷怪蛋，不接入自然生成。
 *
 * <p>攻击走 {@link TitanSmashGoal}：抬手动画先播，真正落锤才结算伤害，且两次挥击之间
 * 留出额外间歇，做出「举锤蓄力 → 砸下 → 缓慢回位」的节奏。举手与落锤各自配了金属音。
 */
public class BlackguardTitan extends Monster {

    /** 客户端同步：架盾已经播了多少 tick，0 表示不在架盾。模型据此推进 counter 片段。 */
    private static final EntityDataAccessor<Integer> DATA_COUNTER_PROGRESS =
            SynchedEntityData.defineId(BlackguardTitan.class, EntityDataSerializers.INT);

    /** 架盾持续时长：6 秒。这 6 秒内挨打只记仇，不还手。 */
    public static final int COUNTER_GUARD_TICKS = 120;

    /**
     * 架盾段在 counter 片段里的保持时刻（秒）。
     *
     * <p>作者动画 1.16 秒之前两臂都是「护头架盾」，1.24 秒右臂就开始往后拉做挥击预备了；
     * 所以 6 秒格挡期间停在 1.16 秒，两只手都还举着。
     */
    public static final float COUNTER_GUARD_HOLD = 1.16F;

    /** 反击段时长：动画 1.3 → 2.6 秒，共 26 tick。 */
    private static final int COUNTER_STRIKE_TICKS = 26;

    /** 反击段里落手的时刻：进段 12 tick（动画 1.9 秒，正好砸到地上）。 */
    private static final int STRIKE_HIT_TICK = 12;

    /** 架盾结束后的冷却：5 秒。 */
    private static final int COUNTER_COOLDOWN = 100;

    /** 反击判定距离（格），超出就往前补位再打。 */
    private static final double STRIKE_RANGE = 3.5;

    /** 补位追踪的最大距离（格）：目标跑出这个范围就放弃这一击。 */
    private static final double STRIKE_CHASE = 8.0;

    /** 凋零 I 持续 5 秒。 */
    private static final int WITHER_TICKS = 100;

    /** 架盾已经过去的 tick，同步给客户端当动画时间轴；>0 表示正在格挡。 */
    private int counterElapsed;

    /** 是否已进入反击段（格挡结束后才置真）。 */
    private boolean counterStrikePhase;

    /** 反击段剩余 tick。 */
    private int counterStrikeTicks;

    /** 距离下次可架盾还有多少 tick。 */
    private int counterCooldown;

    /** 本次格挡期间是否挨过打；挨过才在 6 秒结束时反击。 */
    private boolean counterStruck;

    /** 待反击的目标：格挡期间取最后一次打它的生物。 */
    private LivingEntity strikeTarget;

    /** 呼应范围（格）：同一波里其他黑铠跟着一起架盾、一起下砸。 */
    public static final double GUARD_RADIUS = 20.0;

    /** 站桩待命剩余 tick，>0 时不许移动、不许自己起格挡。 */
    private int holdTicks;

    /** 速度是否已被锁成 0，避免每 tick 反复增删修饰符。 */
    private boolean holdSpeedLocked;

    private static final ResourceLocation HOLD_SPEED_ID =
            ResourceLocation.fromNamespaceAndPath("deathwhisper", "titan_hold_speed");

    public BlackguardTitan(EntityType<? extends BlackguardTitan> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_COUNTER_PROGRESS, 0);
    }

    /** 客户端渲染用：架盾已过 tick，>0 表示正在架盾。 */
    public int getCounterProgress() {
        return this.entityData.get(DATA_COUNTER_PROGRESS);
    }

    /** 架盾中：站在原地铁桩，不挥锤。 */
    public boolean isCountering() {
        return this.getCounterProgress() > 0;
    }

    /** 黑铠殓骸属性：厚血、重甲与韧性、高击退抗性、慢移速、重击。 */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 80.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.ATTACK_DAMAGE, 5.0)
                .add(Attributes.ARMOR, 12.0)
                .add(Attributes.ARMOR_TOUGHNESS, 8.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 28.0);
    }

    /** 击杀奖励经验：固定 6 点。{@code getExperienceReward} 为 final，只能覆盖底层。 */
    @Override
    protected int getBaseExperienceReward() {
        return 6;
    }

    /** 掉 2~4 块黑铠残片，铆接成板后用于殓骸黑盾。 */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        int count = 2 + this.getRandom().nextInt(3);
        this.spawnAtLocation(new ItemStack(ProtoItems.BLACKGUARD_FRAGMENT.get(), count));
    }

    /** 专属待机声：厚重金属摩擦与低频轰鸣。 */
    @Override
    protected SoundEvent getAmbientSound() {
        return ProtoSounds.TITAN_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ProtoSounds.TITAN_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ProtoSounds.TITAN_DEATH.get();
    }

    /** 体型大、低频重，声量降到 0.65 刚好够压迫感又不轰头。 */
    @Override
    protected float getSoundVolume() {
        return 0.65F;
    }

    /** 待机声间隔拉到 25 秒。 */
    @Override
    public int getAmbientSoundInterval() {
        return 500;
    }

    /**
     * 挥击动作时长：原版 6 tick（0.3 秒）太快，撑不起「举锤蓄力再砸」。
     * 拉长到 26 tick（1.3 秒），配合 {@link TitanSmashGoal} 的伤害延迟与额外间歇，
     * 模型里的三段动作（慢举 → 急砸 → 回位）才能完整播完并被看见。
     */
    @Override
    public int getCurrentSwingDuration() {
        return 26;
    }

    /**
     * 格挡反击的状态推进。
     *
     * <p>节奏：冷却 5 秒 → 有目标就原地架盾 6 秒（这 6 秒内挨打只挡下、不解除也不还手）
     * → 6 秒到点，如果这期间挨过打，就起跳扑向最后一次打它的生物，落手重击并挂凋零 I
     * → 没挨打就白架，格挡结束重新进冷却。
     */
    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            return;
        }

        if (this.counterCooldown > 0) {
            this.counterCooldown--;
        }

        this.tickHold();

        if (this.counterElapsed > 0) {
            this.tickCounter();
            return;
        }

        this.tryStartCounter();
    }

    /** 被同伴的格挡叫停：原地站桩，等对方真的动手才跟着一起反击。 */
    public boolean isHolding() {
        return this.holdTicks > 0;
    }

    private void tickHold() {
        if (this.holdTicks > 0) {
            this.holdTicks--;
        }
        // 纯站桩才清水平速度：起跳扑击那一下不能清，否则冲量下一 tick 就被抹掉
        boolean standing = this.holdTicks > 0
                || (this.counterElapsed > 0 && !this.counterStrikePhase);
        if (standing) {
            this.getNavigation().stop();
            this.setDeltaMovement(0.0, this.getDeltaMovement().y, 0.0);
        }
        this.setHoldSpeedLocked(this.holdTicks > 0 || this.counterElapsed > 0);
    }

    /** 移动速度乘 0：光 stopNavigation 拦不住 AI 每 tick 重新 moveTo。 */
    private void setHoldSpeedLocked(boolean locked) {
        if (locked == this.holdSpeedLocked) {
            return;
        }
        this.holdSpeedLocked = locked;
        var speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        if (locked) {
            speed.addOrUpdateTransientModifier(new AttributeModifier(HOLD_SPEED_ID, -1.0,
                    AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        } else {
            speed.removeModifier(HOLD_SPEED_ID);
        }
    }

    /** 别人开始架盾：20 格内其他黑铠一起站住，等着同一波反击。 */
    private void rallyGuard() {
        for (BlackguardTitan ally : this.level().getEntitiesOfClass(BlackguardTitan.class,
                this.getBoundingBox().inflate(GUARD_RADIUS),
                o -> o != this && o.isAlive() && !o.isCountering())) {
            ally.holdTicks = Math.max(ally.holdTicks, COUNTER_GUARD_TICKS + COUNTER_STRIKE_TICKS + 40);
        }
    }

    /** 发起者真的扑出去了：站着等的那批直接套用同一段 counter 动作，一起扑上去。 */
    private void signalSlam() {
        LivingEntity attacker = this.strikeTarget;
        for (BlackguardTitan ally : this.level().getEntitiesOfClass(BlackguardTitan.class,
                this.getBoundingBox().inflate(GUARD_RADIUS),
                o -> o != this && o.isAlive() && o.holdTicks > 0)) {
            ally.joinCounter(attacker);
        }
    }

    /** 白架没打起来：把等着的那批放开。 */
    private void releaseGuard() {
        for (BlackguardTitan ally : this.level().getEntitiesOfClass(BlackguardTitan.class,
                this.getBoundingBox().inflate(GUARD_RADIUS),
                o -> o != this && o.holdTicks > 0)) {
            ally.holdTicks = 0;
        }
    }

    /**
     * 跟着带头人一起反击。
     *
     * <p>动作不做新的：直接把实体状态推进 counter 片段的「反击段」，
     * 播的就是带头人同一段 1.3 → 2.6 秒的起跳下砸，落手时刻也一致。
     */
    private void joinCounter(LivingEntity attacker) {
        if (this.counterElapsed > 0) {
            return;
        }
        this.holdTicks = 0;
        this.counterCooldown = COUNTER_COOLDOWN;
        this.counterElapsed = COUNTER_GUARD_TICKS;
        this.counterStrikePhase = true;
        this.counterStrikeTicks = COUNTER_STRIKE_TICKS;
        this.counterStruck = true;
        LivingEntity target = attacker != null && attacker.isAlive() ? attacker : this.getTarget();
        this.strikeTarget = target;
        this.entityData.set(DATA_COUNTER_PROGRESS, COUNTER_GUARD_TICKS);
        this.playSound(SoundEvents.SHIELD_BLOCK, 0.9F, 0.85F);
        this.getNavigation().stop();
        if (target != null && target.isAlive()) {
            this.lungeAt(target);
        }
    }

    private void tickCounter() {
        // 格挡和反击都不许追人，原地站桩
        this.getNavigation().stop();

        if (this.counterStrikePhase) {
            this.tickCounterStrike();
            return;
        }

        this.counterElapsed++;
        if (this.counterElapsed > COUNTER_GUARD_TICKS) {
            if (this.counterStruck) {
                this.beginCounterStrike();
            } else {
                this.endCounter();
            }
            return;
        }
        this.entityData.set(DATA_COUNTER_PROGRESS, Math.min(this.counterElapsed, COUNTER_GUARD_TICKS));
    }

    /** 格挡到点、且这期间挨过打：补一声响，起跳扑向攻击者。 */
    private void beginCounterStrike() {
        this.counterStrikePhase = true;
        this.counterStrikeTicks = COUNTER_STRIKE_TICKS;
        this.entityData.set(DATA_COUNTER_PROGRESS, COUNTER_GUARD_TICKS);
        this.playSound(SoundEvents.SHIELD_BLOCK, 0.9F, 0.85F);
        this.signalSlam();
        LivingEntity target = this.strikeTarget;
        if (target != null && target.isAlive()) {
            this.lungeAt(target);
        }
    }

    private void tickCounterStrike() {
        this.counterStrikeTicks--;
        int elapsed = COUNTER_STRIKE_TICKS - this.counterStrikeTicks;
        if (elapsed == STRIKE_HIT_TICK) {
            this.resolveCounterStrike();
        }
        if (this.counterStrikeTicks <= 0) {
            this.endCounter();
            return;
        }
        this.entityData.set(DATA_COUNTER_PROGRESS, COUNTER_GUARD_TICKS + elapsed);
    }

    private void tryStartCounter() {
        if (this.counterCooldown > 0 || this.isDeadOrDying() || this.isHolding()) {
            return;
        }
        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive() || LegionAlliance.isLegionAlly(this, target)) {
            return;
        }
        this.counterElapsed = 1;
        this.counterStrikePhase = false;
        this.counterStrikeTicks = 0;
        this.counterStruck = false;
        this.strikeTarget = null;
        this.getNavigation().stop();
        this.entityData.set(DATA_COUNTER_PROGRESS, this.counterElapsed);
        this.playSound(SoundEvents.SHIELD_BLOCK, 0.7F, 0.7F);
        this.rallyGuard();
    }

    /**
     * 格挡期间挨打：挡下大部分伤害，并记下是谁打的。
     *
     * <p>不解除格挡、不立刻还手——要等 6 秒格挡走完再算账。
     * 只认实体来源，摔落/火焰/魔法无实体攻击者一律照常受伤，避免站桩无敌。
     */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!this.level().isClientSide() && this.counterElapsed > 0 && !this.counterStrikePhase) {
            Entity attacker = source.getEntity();
            if (attacker instanceof LivingEntity living && !LegionAlliance.isLegionAlly(this, living)) {
                this.counterStruck = true;
                this.strikeTarget = living;
                this.playSound(SoundEvents.SHIELD_BLOCK, 0.9F, 0.85F);
                amount *= 0.2F;
            }
        }
        return super.hurt(source, amount);
    }

    /** 朝目标方向给一记跳扑：转向 + 水平冲量 + 起跳速度。 */
    private void lungeAt(LivingEntity target) {
        this.getLookControl().setLookAt(target, 30.0F, 30.0F);
        this.getNavigation().stop();
        double dx = target.getX() - this.getX();
        double dz = target.getZ() - this.getZ();
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (distance < 0.01) {
            return;
        }
        // 水平速度卡在 0.6 格/tick 以内：再快就一帧跨好几格，看着像瞬移、像掉帧。
        // 剩下的距离交给空中的持续推行和落手前的补位。
        double speed = Math.min(0.6, Math.max(0.22, distance * 0.16));
        this.setDeltaMovement(dx / distance * speed, 0.5, dz / distance * speed);
        this.hasImpulse = true;
    }

    /** 反击落手：追踪到位后造成一次重击并挂凋零 I 5 秒。 */
    private void resolveCounterStrike() {
        LivingEntity target = this.strikeTarget;
        this.strikeTarget = null;
        if (target == null || !target.isAlive()) {
            return;
        }

        double distanceSqr = this.distanceToSqr(target);
        if (distanceSqr > STRIKE_RANGE * STRIKE_RANGE) {
            if (distanceSqr > STRIKE_CHASE * STRIKE_CHASE) {
                return;
            }
            // 目标躲开了：跳扑没跟到位，最后一步补到它身前再落手
            this.getLookControl().setLookAt(target, 30.0F, 30.0F);
            double dx = target.getX() - this.getX();
            double dz = target.getZ() - this.getZ();
            double distance = Math.sqrt(dx * dx + dz * dz);
            double advance = Math.max(0.0, distance - 1.6);
            this.setPos(this.getX() + dx / distance * advance, this.getY(),
                    this.getZ() + dz / distance * advance);
            this.getNavigation().stop();
        }

        this.playSound(SoundEvents.ANVIL_LAND, 0.6F, 0.7F);
        this.swing(InteractionHand.MAIN_HAND);
        this.doHurtTarget(target);
        target.addEffect(new MobEffectInstance(MobEffects.WITHER, WITHER_TICKS, 0), this);
    }

    private void endCounter() {
        this.counterElapsed = 0;
        this.counterStrikePhase = false;
        this.counterStrikeTicks = 0;
        this.counterStruck = false;
        this.strikeTarget = null;
        this.counterCooldown = COUNTER_COOLDOWN;
        this.entityData.set(DATA_COUNTER_PROGRESS, 0);
        this.releaseGuard();
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new TitanSmashGoal(this, 1.0, true));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.6));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));

        // 与亡灵傀儡、游魂射手绑定同一套攻击目标 AI（猎杀任意活体，排除同军团）
        LegionGoals.addLegionTargets(this, this.targetSelector);
    }

    /** 不攻击同阵营盟友（亡灵傀儡、游魂射手），被误伤也不还手。 */
    @Override
    public boolean canAttack(LivingEntity target) {
        return !LegionAlliance.isLegionAlly(this, target) && super.canAttack(target);
    }

    /**
     * 蓄力式近战：在 {@link MeleeAttackGoal} 基础上改三件事。
     *
     * <ul>
     *   <li>起手只播放挥击动画与金属摩擦声，伤害推迟到 {@link #HIT_DELAY} tick 后
     *       （动画砸下的时刻）才结算，不再出现「手刚抬起对方就掉血」；</li>
     *   <li>落锤瞬间补一声铁砧落地音；</li>
     *   <li>在父类 20 tick 冷却之外再加 {@link #EXTRA_COOLDOWN}，两次落锤实际间隔约 2.8 秒。</li>
     * </ul>
     */
    private static final class TitanSmashGoal extends MeleeAttackGoal {

        /** 从起手到落锤的延迟（tick）。挥击总长 26 tick，16 tick 约在砸下进行中。 */
        private static final int HIT_DELAY = 16;

        /** 父类 20 tick 冷却之外追加的静止期，撑出蓄力节奏。 */
        private static final int EXTRA_COOLDOWN = 30;

        private int extraCooldown;
        private int pendingHit = -1;
        private LivingEntity pendingTarget;

        TitanSmashGoal(BlackguardTitan mob, double speedModifier, boolean followingTargetEvenIfNotSeen) {
            super(mob, speedModifier, followingTargetEvenIfNotSeen);
        }

        @Override
        public void start() {
            super.start();
            this.extraCooldown = 0;
            this.pendingHit = -1;
            this.pendingTarget = null;
        }

        @Override
        public void tick() {
            if (this.mob instanceof BlackguardTitan titan && titan.isHolding()) {
                // 被同伴的格挡叫停：原地不动，等同一波的下砸
                this.mob.getNavigation().stop();
                return;
            }
            this.tickPendingHit();
            if (this.extraCooldown > 0) {
                this.extraCooldown--;
            }
            super.tick();
        }

        /** 落锤结算：目标仍在近战范围内才吃这一下。 */
        private void tickPendingHit() {
            if (this.pendingHit < 0) {
                return;
            }
            if (this.pendingHit > 0) {
                this.pendingHit--;
                return;
            }
            LivingEntity target = this.pendingTarget;
            this.pendingHit = -1;
            this.pendingTarget = null;
            if (target != null && target.isAlive() && this.mob.isWithinMeleeAttackRange(target)) {
                this.mob.playSound(SoundEvents.ANVIL_LAND, 0.45F, 0.85F);
                this.mob.doHurtTarget(target);
            }
        }

        /** 只起手，不结算伤害；把伤害交给 {@link #tickPendingHit()}。 */
        @Override
        protected void checkAndPerformAttack(LivingEntity target) {
            if (!this.canPerformAttack(target)) {
                return;
            }
            this.resetAttackCooldown();
            this.extraCooldown = EXTRA_COOLDOWN;
            this.mob.swing(InteractionHand.MAIN_HAND);
            // 举手起势的金属摩擦声
            this.mob.playSound(SoundEvents.IRON_GOLEM_STEP, 0.4F, 0.65F);
            this.pendingTarget = target;
            this.pendingHit = HIT_DELAY;
        }

        /** 额外间歇内、上一锤尚未落地、或正在架盾时不接受新的攻击指令。 */
        @Override
        protected boolean isTimeToAttack() {
            if (this.mob instanceof BlackguardTitan titan
                    && (titan.isCountering() || titan.isHolding())) {
                return false;
            }
            return super.isTimeToAttack() && this.extraCooldown <= 0 && this.pendingHit < 0;
        }
    }
}

