package com.lrpe.magiccloak.undead;

import com.lrpe.magiccloak.proto.ProtoSounds;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.server.level.ServerBossEvent;

/**
 * 最终 Boss「亡灵法师」：三阶段施法型首领，唯一能被四凝之剑破防的敌人。
 *
 * <p>外形修长、血量厚、几乎不被击退；不靠近战，靠远程施法与召唤亡灵军团施压。
 * 阶段按血量比例推进，每次跨阶段都会短暂硬直并释放冲击波，给玩家喘息与判断时间。
 *
 * <p>本类先承载实体骨架：属性、Boss 血条、阶段状态机与伤害免疫的入口；
 * 技能（暗影弹、灵魂漩涡、死亡凝视、召唤）在同包的 goal / tick 逻辑中实现。
 */
public class Necromancer extends Monster {

    /** 三个阶段，按血量比例推进。 */
    public enum Stage {
        ONE,
        TWO,
        THREE;

        public static Stage fromHealthFraction(float fraction) {
            if (fraction > 0.66F) {
                return ONE;
            }
            if (fraction > 0.33F) {
                return TWO;
            }
            return THREE;
        }
    }

    /** Boss 血条：紫色进度条，只有附近玩家能看到。 */
    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("entity.magiccloak.necromancer"),
            BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.PROGRESS);

    private Stage stage = Stage.ONE;

    /** 当前施法动画的进行量（tick），由施法 AI 写入，渲染器读取做插值。 */
    private float castTicks;

    /** 当前施法动画的总时长（tick），0 表示没有在施法。 */
    private int castDuration;

    public float getCastTicks() {
        if (castDuration <= 0) {
            return 0.0F;
        }
        return Math.min(1.0F, castTicks / (float) castDuration);
    }

    /** 由施法 AI 调用：开始一段施法动作。 */
    public void beginCast(int durationTicks) {
        this.castDuration = Math.max(1, durationTicks);
        this.castTicks = 0.0F;
    }

    /** 施法动作推进；返回 false 表示这段施法已结束。 */
    private boolean tickCast() {
        if (this.castDuration <= 0) {
            return false;
        }
        this.castTicks += 1.0F;
        if (this.castTicks >= this.castDuration) {
            this.castDuration = 0;
            this.castTicks = 0.0F;
            return false;
        }
        return true;
    }

    /** 刚跨阶段的硬直剩余 tick；大于 0 时不移动、不施法。 */
    private int stageTransitionTicks;

    /** 跨阶段硬直时长（tick）。 */
    private static final int STAGE_TRANSITION_TICKS = 40;

    public Necromancer(EntityType<? extends Necromancer> type, Level level) {
        super(type, level);
        this.xpReward = 50;
        this.setPersistenceRequired();
    }

    /** 亡灵法师属性：极高血量与击退抗性、慢速、无近战（伤害全走技能）。 */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 320.0)
                .add(Attributes.MOVEMENT_SPEED, 0.20)
                .add(Attributes.ATTACK_DAMAGE, 6.0)
                .add(Attributes.ARMOR, 10.0)
                .add(Attributes.ARMOR_TOUGHNESS, 8.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.9)
                .add(Attributes.FOLLOW_RANGE, 40.0);
    }

    @Override
    protected int getBaseExperienceReward() {
        return 50;
    }

    public Stage getStage() {
        return stage;
    }

    public boolean isStageTransitioning() {
        return stageTransitionTicks > 0;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        // 走位与朝向：Boss 只负责保持距离与面向玩家，输出交给技能
        this.goalSelector.addGoal(6, new WaterAvoidingRandomStrollGoal(this, 0.6));
        this.goalSelector.addGoal(7, new LookAtPlayerGoal(this, Player.class, 40.0F));
        this.goalSelector.addGoal(8, new RandomLookAroundGoal(this));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            return;
        }

        if (this.stageTransitionTicks > 0) {
            this.stageTransitionTicks--;
        }
        this.tickCast();

        // 血量比例推进阶段
        float fraction = this.getHealth() / this.getMaxHealth();
        Stage target = Stage.fromHealthFraction(fraction);
        if (target != this.stage) {
            this.stage = target;
            this.stageTransitionTicks = STAGE_TRANSITION_TICKS;
            this.onStageChange();
        }

        this.bossEvent.setProgress(fraction);
    }

    /** 阶段切换时的表现：硬直、音效与冲击波（视觉层由粒子/渲染补充）。 */
    protected void onStageChange() {
        this.playSound(SoundEvents.WITHER_SPAWN, 1.0F, 0.6F + this.stage.ordinal() * 0.15F);
        this.getNavigation().stop();
    }

    // ---- Boss 血条可见性 ----

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossEvent.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossEvent.removePlayer(player);
    }

    // ---- 音效 ----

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

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }
}
