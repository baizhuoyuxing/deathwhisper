package com.lrpe.deathwhisper.invasion;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.proto.ProtoEntities;
import com.lrpe.deathwhisper.proto.ProtoSounds;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;

import java.util.List;

/**
 * 系统 B「灵魂入侵」的亡灵傀儡：敌对人形实体，会主动猎杀附近任意生物（含原版动物、怪物）。
 *
 * <p>每次击杀后进入「引导」状态：在自身正前方召唤一个衍生传送门能量体并原地站立
 * {@link #CHANNEL_DURATION}（10 秒），期间完全冻结 AI，给玩家充足的反应时间。
 * 引导顺利结束才推进全局灵魂进度；若傀儡在引导期间被击败，其衍生传送门会随之一并消失，
 * 本次取魂被阻止。
 *
 * <p>继承原版僵尸以复用其属性、人形模型与渲染；但完全重写 {@link #registerGoals()}
 * 替换默认目标为「猎杀任意生物」，并关闭阳光燃烧、破门、水中转化等僵尸专属行为。
 */
public class UndeadPuppet extends Zombie {

    /** 引导持续时间（tick）：10 秒，与衍生传送门寿命一致。 */
    public static final int CHANNEL_DURATION = 200;

    /** 衍生传送门生成在傀儡正前方的距离（格）。 */
    private static final double PORTAL_DISTANCE = 2.0;

    /** 察觉大型生物时的集结半径（格）：这个范围内的傀儡都会被喊来一起打。 */
    private static final double RALLY_RANGE = 64.0;

    /** 集结检查的节流间隔（tick）。 */
    private static final int RALLY_CHECK_INTERVAL = 10;

    /** 集结期间临时提升的索敌上限（格），保证从 64 格外被喊来的傀儡不会半路放弃目标。 */
    private static final double RALLY_FOLLOW_BONUS = 64.0;

    /** 集结索敌加成所用的修饰符 id，方便成对增删。 */
    private static final ResourceLocation RALLY_FOLLOW_ID =
            ResourceLocation.fromNamespaceAndPath(Deathwhisper.MODID, "puppet_rally_follow");

    /** 疾行加速所用的修饰符 id。 */
    private static final ResourceLocation RALLY_SPEED_ID =
            ResourceLocation.fromNamespaceAndPath(Deathwhisper.MODID, "puppet_rally_speed");

    /** 被召集后的疾行持续时间（tick）：30 秒，追击途中一直被召集就会一直疾行。 */
    private static final int RALLY_HASTE_TICKS = 600;

    /** 疾行相对普通行走的加成：+20%。 */
    private static final double RALLY_SPEED_BONUS = 0.2;

    /** 客户端同步：是否处于被召集的疾行状态，模型据此改播 run 片段。 */
    private static final EntityDataAccessor<Boolean> DATA_RALLYING =
            SynchedEntityData.defineId(UndeadPuppet.class, EntityDataSerializers.BOOLEAN);

    /** 疾行剩余 tick；<=0 表示正常走。 */
    private int rallyHasteTicks;

    /** 引导剩余 tick：0 表示正常状态，>0 表示正在引导。 */
    private int channelTicks = 0;

    /** 本次引导结束后要推进的灵魂点数：普通猎物 1，大型猎物 10。 */
    private int channelSoulValue = SoulValues.NORMAL;

    /** 下一次集结检查的冷却 tick。 */
    private int rallyCheckCooldown = 0;

    /** 当前傀儡制造并持有的衍生传送门；正常状态下为 {@code null}。 */
    private SoulPortalEntity ownedPortal;

    public UndeadPuppet(EntityType<? extends Zombie> type, Level level) {
        super(type, level);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_RALLYING, false);
    }

    /** 客户端渲染用：当前是否在疾行。 */
    public boolean isRallying() {
        return this.entityData.get(DATA_RALLYING);
    }

    /** 亡灵傀儡属性：比普通僵尸厚血、明显更快、略高攻，并带少量击退抗性。 */
    public static AttributeSupplier.Builder createAttributes() {
        return Zombie.createAttributes()
                .add(Attributes.MAX_HEALTH, 30.0)
                .add(Attributes.MOVEMENT_SPEED, 0.4)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
                // 索敌半径 10 格：只打近身目标（翼龙送到脚边的猎物仍由 setTarget 强锁）
                .add(Attributes.FOLLOW_RANGE, 10.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.2)
                .add(Attributes.SPAWN_REINFORCEMENTS_CHANCE, 0.0);
    }

    /** 击杀奖励经验：固定 6 点（原版僵尸是 5+随机）。{@code getExperienceReward} 为 final，只能覆盖底层。 */
    @Override
    protected int getBaseExperienceReward() {
        return 6;
    }

    /** 作者 attack 动画时长 1.4 秒，对应 28 tick；让近战挥击完整播完。 */
    @Override
    public int getCurrentSwingDuration() {
        return 28;
    }

    /** 专属待机声：腐骸的低沉喘息。 */
    @Override
    protected SoundEvent getAmbientSound() {
        return ProtoSounds.PUPPET_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ProtoSounds.PUPPET_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ProtoSounds.PUPPET_DEATH.get();
    }

    /** 声量压到一半：成堆出现时不再糊成一片。 */
    @Override
    protected float getSoundVolume() {
        return 0.5F;
    }

    /** 待机声间隔拉到 30 秒，避免几只傀儡轮流喘息。 */
    @Override
    public int getAmbientSoundInterval() {
        return 600;
    }

    @Override
    protected void registerGoals() {
        // 完全替换僵尸的默认目标，不调用 super.registerGoals()
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(1, new MeleeAttackGoal(this, 1.0, true));
        this.goalSelector.addGoal(2, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(4, new RandomLookAroundGoal(this));

        // 与游魂射手、黑铠殓骸绑定同一套攻击目标 AI（猎杀任意活体，排除同军团）
        LegionGoals.addLegionTargets(this, this.targetSelector);
    }

    /**
     * 军团盟友不可被选为攻击目标。
     *
     * <p>{@code NearestAttackableTargetGoal} 之外，{@link HurtByTargetGoal}
     * 也会在受击时把攻击者塞成目标，这里统一在 {@code canAttack} 兜底拦截，
     * 保证傀儡即使被射手/黑铠误伤也不会还手。
     */
    @Override
    public boolean canAttack(LivingEntity target) {
        return !LegionAlliance.isLegionAlly(this, target) && super.canAttack(target);
    }

    /**
     * 击杀后开始引导：在正前方召唤衍生传送门，原地站立 10 秒。
     * 由取魂事件在服务端调用；若已在引导则忽略。
     *
     * @param soulValue 本次引导结束后推进的灵魂点数（普通 1，大型 10）
     */
    public void beginChanneling(int soulValue) {
        if (this.channelTicks > 0 || !(this.level() instanceof ServerLevel level)) {
            return;
        }
        this.channelSoulValue = Math.max(1, soulValue);

        // 正前方单位向量：yaw=0 时面向 +Z
        float yaw = this.getYRot();
        float rot = yaw * ((float) Math.PI / 180.0F);
        double dx = -Mth.sin(rot) * PORTAL_DISTANCE;
        double dz = Mth.cos(rot) * PORTAL_DISTANCE;

        // 生成在傀儡上半身（脸/胸）高度，而非脚边
        double portalY = this.getY() + 1.0;
        SoulPortalEntity portal = new SoulPortalEntity(
                ProtoEntities.SOUL_PORTAL.get(), level,
                this.getX() + dx, portalY, this.getZ() + dz);
        // 寿命与引导同步；即使宿主引用意外丢失，能量体到时也会自行消散兜底
        portal.setLifetime(CHANNEL_DURATION);
        level.addFreshEntity(portal);
        this.ownedPortal = portal;

        this.channelTicks = CHANNEL_DURATION;
        this.getNavigation().stop();
        this.setTarget(null);
        // 引导期间不参与集结，索敌加成也收回
        this.setRallyReach(false);
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            return;
        }
        if (this.channelTicks > 0) {
            // 引导期间保持静止，保险地停止导航
            this.getNavigation().stop();
            this.channelTicks--;
            if (this.channelTicks <= 0) {
                completeChanneling();
            }
            return;
        }
        this.tickRallyHaste();
        this.tickRally();
    }

    /** 疾行计时：被召集后跑 30 秒，期间一直被召集就不断续期。 */
    private void tickRallyHaste() {
        if (this.rallyHasteTicks <= 0) {
            return;
        }
        this.rallyHasteTicks--;
        if (this.rallyHasteTicks <= 0) {
            this.setRallyHaste(false);
        }
    }

    /** 被同伴喊去围殴：切疾行、移速 +20%，并锁定目标。 */
    private void markRallied(LivingEntity target) {
        this.rallyHasteTicks = RALLY_HASTE_TICKS;
        this.setRallyHaste(true);
        if (this.getTarget() != target) {
            this.setTarget(target);
        }
    }

    /** 收放疾行的移速加成与客户端标记。 */
    private void setRallyHaste(boolean enabled) {
        AttributeInstance speed = this.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            if (enabled) {
                if (!speed.hasModifier(RALLY_SPEED_ID)) {
                    speed.addTransientModifier(new AttributeModifier(
                            RALLY_SPEED_ID, RALLY_SPEED_BONUS,
                            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
                }
            } else if (speed.hasModifier(RALLY_SPEED_ID)) {
                speed.removeModifier(RALLY_SPEED_ID);
            }
        }
        this.entityData.set(DATA_RALLYING, enabled);
    }

    /**
     * 集结：当前目标是大型生物时，把 {@link #RALLY_RANGE} 内的傀儡全部喊过来一起打。
     *
     * <p>被喊来的傀儡如果本来没目标，就直接锁定这只大型生物；同时给所有参战傀儡
     * 临时加上 {@link #RALLY_FOLLOW_BONUS} 的索敌上限，否则 FOLLOW_RANGE 只有 10 格的
     * 傀儡走到半路就会被原版目标 Goal 判定超距而放弃。
     */
    private void tickRally() {
        LivingEntity target = this.getTarget();
        boolean rallying = target != null && target.isAlive()
                && SoulValues.isLarge(target)
                && !LegionAlliance.isLegionAlly(this, target);
        this.setRallyReach(rallying);

        if (!rallying) {
            return;
        }
        if (this.rallyCheckCooldown > 0) {
            this.rallyCheckCooldown--;
            return;
        }
        this.rallyCheckCooldown = RALLY_CHECK_INTERVAL;

        List<UndeadPuppet> allies = this.level().getEntitiesOfClass(
                UndeadPuppet.class,
                this.getBoundingBox().inflate(RALLY_RANGE),
                p -> p != this && p.isAlive() && p.channelTicks == 0);
        for (UndeadPuppet ally : allies) {
            LivingEntity current = ally.getTarget();
            if (current == null || !current.isAlive() || current == target) {
                ally.markRallied(target);
            }
        }
    }

    /** 收放集结用的临时索敌加成。 */
    private void setRallyReach(boolean enabled) {
        AttributeInstance follow = this.getAttribute(Attributes.FOLLOW_RANGE);
        if (follow == null) {
            return;
        }
        if (enabled) {
            if (!follow.hasModifier(RALLY_FOLLOW_ID)) {
                follow.addTransientModifier(new AttributeModifier(
                        RALLY_FOLLOW_ID, RALLY_FOLLOW_BONUS,
                        AttributeModifier.Operation.ADD_VALUE));
            }
        } else if (follow.hasModifier(RALLY_FOLLOW_ID)) {
            follow.removeModifier(RALLY_FOLLOW_ID);
        }
    }

    /** 引导顺利结束：传送门消散，并推进全局灵魂进度。 */
    private void completeChanneling() {
        this.channelTicks = 0;
        if (this.ownedPortal != null) {
            if (this.ownedPortal.isAlive()) {
                this.ownedPortal.discard();
            }
            this.ownedPortal = null;
        }

        if (this.level() instanceof ServerLevel level) {
            SoulInvasionState state = SoulInvasionState.get(level);
            if (state.isCollecting() && state.addSoul(this.channelSoulValue)) {
                InvasionManager.trigger(level, this.blockPosition());
            }
        }
        this.channelSoulValue = SoulValues.NORMAL;
    }

    /** 引导期间冻结全部 AI（goal/target selector、移动、攻击均不执行）。 */
    @Override
    protected boolean isImmobile() {
        return this.channelTicks > 0 || super.isImmobile();
    }

    /**
     * 傀儡被移除（被击败、消失、卸载）时，其衍生传送门一并消失。
     */
    @Override
    public void remove(Entity.RemovalReason reason) {
        if (this.ownedPortal != null) {
            if (this.ownedPortal.isAlive()) {
                this.ownedPortal.discard();
            }
            this.ownedPortal = null;
        }
        super.remove(reason);
    }

    /** 亡灵傀儡不在阳光下燃烧，保证白天也能持续猎杀。 */
    @Override
    protected boolean isSunSensitive() {
        return false;
    }

    /** 不破门。 */
    @Override
    protected boolean supportsBreakDoorGoal() {
        return false;
    }

    /** 不在水中转化为其他亡灵。 */
    @Override
    protected boolean convertsInWater() {
        return false;
    }
}
