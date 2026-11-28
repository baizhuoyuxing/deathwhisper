package com.lrpe.deathwhisper.undead;

import com.lrpe.deathwhisper.invasion.LegionAlliance;
import com.lrpe.deathwhisper.invasion.LegionGoals;
import com.lrpe.deathwhisper.proto.ProtoItems;
import com.lrpe.deathwhisper.proto.ProtoSounds;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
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

    public BlackguardTitan(EntityType<? extends BlackguardTitan> type, Level level) {
        super(type, level);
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

        /** 额外间歇内、或上一锤尚未落地时不接受新的攻击指令。 */
        @Override
        protected boolean isTimeToAttack() {
            return super.isTimeToAttack() && this.extraCooldown <= 0 && this.pendingHit < 0;
        }
    }
}
