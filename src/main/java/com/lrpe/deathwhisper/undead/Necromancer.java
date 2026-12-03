package com.lrpe.deathwhisper.undead;

import com.lrpe.deathwhisper.gear.KingSlayerSword;
import com.lrpe.deathwhisper.invasion.EndingSequence;
import com.lrpe.deathwhisper.invasion.SoulInvasionState;
import com.lrpe.deathwhisper.invasion.UndeadPuppet;
import com.lrpe.deathwhisper.proto.ProtoEntities;
import com.lrpe.deathwhisper.proto.ProtoItems;
import com.lrpe.deathwhisper.proto.ProtoSounds;
import com.lrpe.deathwhisper.realm.RealmBlocks;
import com.lrpe.deathwhisper.realm.SoulPhylacteryBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.ChatFormatting;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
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

    /**
     * Boss 血条：紫色进度条，只有附近玩家能看到。
     *
     * <p>血条名字单独走 {@code deathwhisper.boss.name}（显示「塞拉恩…」），
     * 与实体的真名分开——玩家击倒他、听到“我只是看守大门的守卫罢了”时才揭穿身份。
     */
    private final ServerBossEvent bossEvent = new ServerBossEvent(
            Component.translatable("deathwhisper.boss.name"),
            BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.PROGRESS);

    /** Boss 召唤物统一标记，用于阵亡时整队消散。 */
    public static final String MINION_TAG = "deathwhisper_boss_minion";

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

    /** 各技能冷却（tick）。 */
    private int boltCooldown;
    private int summonCooldown = 40;
    private int waveCooldown;
    private int gazeCooldown;
    private int blinkCooldown;

    /** 死亡凝视蓄力剩余 tick；>0 表示正在蓄力，归零时结算。 */
    private int gazePendingTicks;
    /** 凝视锁定的目标。 */
    private LivingEntity gazeTarget;

    /** 受击触发的闪现排队 tick；>0 表示延后几 tick 再在 tick 中执行。 */
    private int blinkPendingTicks;

    // ---- 魂匣借魂复活 ----

    /** 正在借魂重塑：期间无敌、不动、不施法，直到读条结束或魂匣被毁。 */
    private boolean reviving;
    private int reviveTicks;
    /** 本次战斗是否已经掉落过诛王剑（首次倒下掉一次，避免复活后重复掉）。 */
    private boolean swordDropped;
    /** 魂匣是否已在 Boss 附近补放（只做一次）。 */
    private boolean vesselEnsured;
    /** 当前绑定的魂匣位置；重塑期间每 tick 校验它是否还在。 */
    @Nullable
    private BlockPos vesselPos;

    /** 借魂重塑时长（tick）：6 秒。 */
    private static final int REVIVE_TICKS = 120;
    /** 六秒内没能毁掉魂匣：满血复活。 */
    private static final float REVIVE_FULL_HEALTH = 1.0F;
    /** 六秒内毁掉魂匣：半血复活，代价是匣里的魂全散出来。 */
    private static final float REVIVE_HALF_HEALTH = 0.5F;
    /** 魂匣搜索半径（格），覆盖整个王座厅。 */
    private static final double VESSEL_RADIUS = 48.0;

    public Necromancer(EntityType<? extends Necromancer> type, Level level) {
        super(type, level);
        this.xpReward = 50;
        this.setPersistenceRequired();
    }

    /** 亡灵法师属性：极高血量与击退抗性、慢速、无近战（伤害全走技能）。 */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 320.0)
                .add(Attributes.MOVEMENT_SPEED, 0.28)
                .add(Attributes.ATTACK_DAMAGE, 4.0)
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

    /**
     * 由魂匣重新召唤时调用：若诛王剑已在玩家手中或落在附近，
     * 标记本场不再掉落，避免重复召唤复制出多把剑。
     */
    public void markSwordAlreadyDropped() {
        this.swordDropped = true;
    }

    /**
     * 是否属于亡灵阵营：本模组的傀儡、游魂射手、黑铠殓骸与法师本身。
     *
     * <p>同阵营互不攻击，是 Boss 仇恨过滤与范围技能共用的判定口径。
     */
    public static boolean isUndeadFaction(LivingEntity entity) {
        return entity instanceof Necromancer
                || entity instanceof UndeadPuppet
                || entity instanceof WraithArcher
                || entity instanceof BlackguardTitan;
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

        // 敌对目标：亡灵阵营之外的所有活体（含玩家、村民、动物、原版亡灵）
        this.targetSelector.addGoal(0, new HurtByTargetGoal(this));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this,
                LivingEntity.class, 10, true, false,
                entity -> !isUndeadFaction(entity)));
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide()) {
            return;
        }

        // 首次 tick 在王座旁补放魂匣（幂等：已存在则只记录位置）
        if (!this.vesselEnsured) {
            this.vesselEnsured = true;
            this.vesselPos = SoulPhylacteryBlock.ensureNearby(
                    (ServerLevel) this.level(), this.blockPosition(), this.getYRot());
        }

        // 借魂重塑期间跳过一切常规 AI/技能/阶段推进
        if (this.reviving) {
            this.tickRevival();
            return;
        }

        if (this.stageTransitionTicks > 0) {
            this.stageTransitionTicks--;
        }
        this.tickCast();

        // 死亡凝视蓄力推进：归零时结算，此时才判定目标是否还在 15 格内
        if (this.gazePendingTicks > 0) {
            this.gazePendingTicks--;
            if (this.gazePendingTicks == 0) {
                if (this.gazeTarget != null && this.gazeTarget.isAlive()) {
                    NecromancerSpells.deathGazeResolve(this, this.gazeTarget);
                }
                this.gazeTarget = null;
            }
        }

        // 受击触发的相位闪现：延后几 tick 结算，避免在伤害流程中途搬动实体
        if (this.blinkPendingTicks > 0) {
            this.blinkPendingTicks--;
            if (this.blinkPendingTicks == 0) {
                LivingEntity blinkTarget = this.getTarget();
                if (blinkTarget != null && blinkTarget.isAlive()) {
                    NecromancerSpells.phaseBlink(this, blinkTarget);
                    // 阶段越高闪得越勤：1→3 秒、2→2.5 秒、3→1.75 秒
                    this.blinkCooldown = switch (this.stage) {
                        case ONE -> 60;
                        case TWO -> 50;
                        case THREE -> 35;
                    };
                }
            }
        }

        // 血量比例推进阶段
        float fraction = this.getHealth() / this.getMaxHealth();
        Stage target = Stage.fromHealthFraction(fraction);
        if (target != this.stage) {
            this.stage = target;
            this.stageTransitionTicks = STAGE_TRANSITION_TICKS;
            this.onStageChange();
        }

        this.bossEvent.setProgress(fraction);

        this.tickSpells();
    }

    /**
     * 受击时按 40% 概率排队一次相位闪现。
     *
     * <p>只在阶段 2/3、冷却完毕且不在阶段硬直时判定；被免疫钩子拦下的攻击
     * 会让 {@code super.hurt} 返回 false，因此不会触发闪现。
     */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        // 借魂重塑读条期间无敌，也不触发受击闪现
        if (this.reviving) {
            return false;
        }

        // 致命一击：若魂匣仍在且不是诛王剑的封印一击，则不倒地死亡，进入借魂重塑
        if (!this.level().isClientSide && amount >= this.getHealth()) {
            boolean kingBlow = source.getWeaponItem() != null
                    && source.getWeaponItem().getItem() instanceof KingSlayerSword;
            if (!kingBlow) {
                BlockPos vessel = this.vesselPos;
                if (vessel == null || !this.level().getBlockState(vessel)
                        .is(RealmBlocks.SOUL_PHYLACTERY.get())) {
                    vessel = SoulPhylacteryBlock.findVessel(
                            this.level(), this.blockPosition(), VESSEL_RADIUS);
                    this.vesselPos = vessel;
                }
                if (vessel != null) {
                    ServerPlayer killer = source.getEntity() instanceof ServerPlayer sp ? sp : null;
                    this.beginRevival(vessel, killer);
                    return true;
                }
            }
        }

        boolean result = super.hurt(source, amount);
        if (result && !this.level().isClientSide
                && !this.isStageTransitioning()
                && this.blinkPendingTicks <= 0
                && this.blinkCooldown <= 0
                && this.getRandom().nextFloat() < 0.4F) {
            this.blinkPendingTicks = 3;
            this.beginCast(16);
        }
        return result;
    }

    // ---- 魂匣借魂：倒下掉剑 → 读条 → 复活；魂匣被毁则真正死亡 ----

    /** 进入借魂重塑：锁 1 血、停移动、把诛王剑塞进击杀者背包并全服提示。 */
    private void beginRevival(BlockPos vessel, @Nullable ServerPlayer killer) {
        this.reviving = true;
        this.reviveTicks = REVIVE_TICKS;
        this.vesselPos = vessel;
        this.setHealth(1.0F);
        this.bossEvent.setProgress(0.0F);
        this.getNavigation().stop();
        this.setDeltaMovement(Vec3.ZERO);
        this.beginCast(REVIVE_TICKS);

        // 第一次被借魂拉起来时，诛王剑从他体内被抽出，直接落进击杀者的背包
        // （玩家当时才发现：原来剑一直藏在“塞拉恩”身上）
        if (!this.swordDropped) {
            this.swordDropped = true;
            ItemStack sword = new ItemStack(ProtoItems.KING_SLAYER_SWORD.get());
            ServerPlayer receiver = killer != null ? killer : this.nearestPlayer(48.0);
            boolean handed = receiver != null && receiver.getInventory().add(sword);
            if (!handed) {
                // 附近没人或背包满：退化成原地掉落，不吞物品
                this.spawnAtLocation(sword, 1.0F);
            }
            this.broadcastBossMessage(Component.translatable("deathwhisper.boss.firstfall")
                    .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
        }

        this.broadcastBossMessage(Component.translatable("deathwhisper.necromancer.revive"));
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SOUL,
                    this.getX(), this.getY() + 1.2, this.getZ(),
                    60, 1.2, 1.4, 1.2, 0.05);
            level.playSound(null, this.getX(), this.getY(), this.getZ(),
                    ProtoSounds.NECRO_DEATH.get(), net.minecraft.sounds.SoundSource.HOSTILE,
                    1.2F, 0.7F);
        }
    }

    /** 重塑读条推进：魂火从魂匣方向流向法师；期间魂匣被毁则半血归来、放魂出匣。 */
    private void tickRevival() {
        this.reviveTicks--;

        if (this.vesselPos == null
                || !this.level().getBlockState(this.vesselPos).is(RealmBlocks.SOUL_PHYLACTERY.get())) {
            // 六秒内砸掉了匣：他只借回一半的力气，匣里的魂却全涌出来了
            BlockPos burstAt = this.vesselPos;
            this.vesselPos = null;
            this.reviveTicks = 0;
            this.burstSouls(burstAt);
            this.finishRevival(REVIVE_HALF_HEALTH, false);
            return;
        }

        if (this.level() instanceof ServerLevel level && this.reviveTicks % 5 == 0) {
            // 法师周身汇聚的魂火
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                    this.getX() + (this.getRandom().nextDouble() - 0.5) * 1.2,
                    this.getY() + 0.5 + this.getRandom().nextDouble() * 2.0,
                    this.getZ() + (this.getRandom().nextDouble() - 0.5) * 1.2,
                    2, 0.0, 0.02, 0.0, 0.01);
            // 魂匣到法师之间的牵引粒子
            Vec3 from = Vec3.atCenterOf(this.vesselPos);
            Vec3 to = this.position().add(0.0, 1.2, 0.0);
            Vec3 p = from.lerp(to, 1.0 - this.reviveTicks / (double) REVIVE_TICKS);
            level.sendParticles(ParticleTypes.SOUL, p.x, p.y, p.z, 2, 0.05, 0.05, 0.05, 0.0);
        }

        if (this.reviveTicks <= 0) {
            // 六秒过去还没人砸匣：完完整整地站起来
            this.finishRevival(REVIVE_FULL_HEALTH, true);
        }
    }

    /**
     * 读条结束：按给定血量比例复活。
     *
     * @param summonLegion 是否走常规的「冲击波 + 召两只黑铠」；
     *                     魂匣被砸碎那次已经放了整支军团出来，不再叠加。
     */
    private void finishRevival(float healthFraction, boolean summonLegion) {
        this.reviving = false;
        this.setHealth(this.getMaxHealth() * healthFraction);
        this.stage = Stage.THREE;
        this.stageTransitionTicks = STAGE_TRANSITION_TICKS;
        this.onStageChange();

        NecromancerSpells.shockwave(this);
        if (summonLegion) {
            NecromancerSpells.summon(this);
        }

        this.broadcastBossMessage(Component.translatable("deathwhisper.necromancer.revived"));
        if (this.level() instanceof ServerLevel level) {
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                    this.getX(), this.getY() + 1.0, this.getZ(),
                    80, 2.4, 1.0, 2.4, 0.08);
        }
    }

    /**
     * 魂匣被砸碎的瞬间：匣里的魂四散而出，在匣的原位置周围立起一支军团。
     *
     * <p>这一批与 Boss 自己召唤的兵一样打 {@link #MINION_TAG}，主人倒下时一起消散。
     */
    private void burstSouls(@Nullable BlockPos vessel) {
        if (!(this.level() instanceof ServerLevel level) || vessel == null) {
            return;
        }
        Vec3 center = Vec3.atCenterOf(vessel);
        level.sendParticles(ParticleTypes.SOUL, center.x, center.y + 0.8, center.z,
                140, 3.2, 2.4, 3.2, 0.07);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, center.x, center.y + 0.5, center.z,
                80, 2.6, 1.8, 2.6, 0.05);
        level.playSound(null, center.x, center.y, center.z,
                ProtoSounds.NECRO_SUMMON.get(), net.minecraft.sounds.SoundSource.HOSTILE, 1.5F, 0.55F);

        // 5 傀儡 → 4 翼龙 → 1 黑铠，按 10 个方位均匀铺开
        spawnAround(level, center, 0, 5, 0.4, ProtoEntities.UNDEAD_PUPPET.get());
        spawnAround(level, center, 2.0, 4, 2.2, ProtoEntities.SKELETAL_PTEROSAUR.get());
        spawnAround(level, center, 0.4, 1, 4.6, ProtoEntities.BLACKGUARD_TITAN.get());
    }

    /** 在中心点周围环形生成若干亡灵，逐个打上主人标记。 */
    private void spawnAround(ServerLevel level, Vec3 center, double yOffset,
                             int count, double baseAngle, EntityType<?> type) {
        for (int i = 0; i < count; i++) {
            Entity mob = type.create(level);
            if (mob == null) {
                continue;
            }
            double angle = baseAngle + (Math.PI * 2.0 / 10.0) * i
                    + this.getRandom().nextDouble() * 0.25;
            double radius = 3.0 + this.getRandom().nextDouble() * 2.5;
            mob.moveTo(center.x + Math.cos(angle) * radius,
                    center.y + yOffset,
                    center.z + Math.sin(angle) * radius,
                    (float) (this.getRandom().nextDouble() * 360.0), 0.0F);
            if (mob instanceof Mob minion) {
                minion.setPersistenceRequired();
                minion.addTag(MINION_TAG);
            }
            level.addFreshEntity(mob);
        }
    }

    /** 给 Boss 附近的玩家发一条聊天提示。 */
    private void broadcastBossMessage(Component message) {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        for (ServerPlayer player : level.players()) {
            if (player.distanceToSqr(this) <= 64.0 * 64.0) {
                player.sendSystemMessage(message);
            }
        }
    }

    /** 击杀者缺失（摔死、环境伤害、傀儡补刀）时，找一个最近的玩家接收诛王剑。 */
    @Nullable
    private ServerPlayer nearestPlayer(double radius) {
        if (!(this.level() instanceof ServerLevel level)) {
            return null;
        }
        ServerPlayer best = null;
        double bestSqr = radius * radius;
        for (ServerPlayer player : level.players()) {
            double d = player.distanceToSqr(this);
            if (d <= bestSqr) {
                best = player;
                bestSqr = d;
            }
        }
        return best;
    }

    /**
     * 技能驱动：按阶段选技能、扣冷却、触发施法动画。
     *
     * <p>同一 tick 只结算一个技能，避免多个 beginCast 互相覆盖动画。
     */
    private void tickSpells() {
        if (this.boltCooldown > 0) {
            this.boltCooldown--;
        }
        if (this.summonCooldown > 0) {
            this.summonCooldown--;
        }
        if (this.waveCooldown > 0) {
            this.waveCooldown--;
        }
        if (this.gazeCooldown > 0) {
            this.gazeCooldown--;
        }
        if (this.blinkCooldown > 0) {
            this.blinkCooldown--;
        }

        // 阶段切换硬直期间不施法
        if (this.isStageTransitioning()) {
            return;
        }

        LivingEntity target = this.getTarget();
        if (target == null || !target.isAlive()) {
            return;
        }
        double distSqr = this.distanceToSqr(target);

        // 阶段 3 近身：灵魂漩涡优先
        if (this.stage == Stage.THREE && this.waveCooldown <= 0 && distSqr < 64.0) {
            this.beginCast(30);
            NecromancerSpells.shockwave(this);
            this.waveCooldown = 260;
            return;
        }

        // 阶段 2/3：召唤亡灵（2 只黑铠殓骸）
        if (this.stage != Stage.ONE && this.summonCooldown <= 0) {
            this.beginCast(40);
            NecromancerSpells.summon(this);
            this.summonCooldown = this.stage == Stage.TWO ? 360 : 260;
            return;
        }

        // 阶段 3 中近距离：死亡凝视（蓄力 2 秒，蓄力结束时目标仍在 15 格内才命中）
        if (this.stage == Stage.THREE && this.gazeCooldown <= 0
                && this.gazePendingTicks <= 0
                && distSqr > 9.0 && distSqr < 225.0) {
            this.beginCast(56);
            this.gazePendingTicks = 40;
            this.gazeTarget = target;
            NecromancerSpells.deathGazeCharge(this, target);
            this.gazeCooldown = 280;
            return;
        }

        // 中远距离：暗影弹
        if (this.boltCooldown <= 0 && distSqr > 25.0 && distSqr < 1600.0) {
            this.beginCast(24);
            NecromancerSpells.shadowBolt(this, target);
            this.boltCooldown = switch (this.stage) {
                case ONE -> 110;
                case TWO -> 80;
                case THREE -> 58;
            };
        }
    }

    /** 阶段切换时的表现：硬直、音效与冲击波（视觉层由粒子/渲染补充）。 */
    protected void onStageChange() {
        this.playSound(ProtoSounds.NECRO_PHASE.get(), 1.0F, 0.85F + this.stage.ordinal() * 0.1F);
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

    /**
     * 阵亡收尾：关掉 Boss 血条，并让它召唤的亡灵随主人一起消散。
     *
     * <p>{@link ServerBossEvent} 不会自己消失，不在这里关闭，玩家会一直看到
     * 一条停在 0 血量的紫色血条。军团同理——不清理的话战斗结束后还会被追着打。
     */
    @Override
    public void die(DamageSource source) {
        this.bossEvent.setVisible(false);
        this.bossEvent.removeAllPlayers();
        this.clearMinions();
        // 诛王剑在首次借魂倒下时已掉过一次；只有未触发过复活（魂匣先毁/被剑封印）
        // 的战斗才在这里掉落，避免一把剑重复出现。
        if (!this.swordDropped) {
            this.swordDropped = true;
            this.spawnAtLocation(new ItemStack(ProtoItems.KING_SLAYER_SWORD.get()));
        }
        // 首领倒下 → 入侵结束、台词逐句播报、传送门开始收束。
        // 通关后由魂匣重新召唤的法师再次阵亡时，不再重复播结局/收门。
        if (this.level() instanceof ServerLevel serverLevel
                && !SoulInvasionState.get(serverLevel).isFinished()) {
            EndingSequence.start(serverLevel);
        }
        super.die(source);
    }

    /** 清除本 Boss 召唤出的亡灵（按 {@link #MINION_TAG} 标记，只认自己召的）。 */
    private void clearMinions() {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        AABB area = this.getBoundingBox().inflate(64.0);
        for (LivingEntity minion : level.getEntitiesOfClass(LivingEntity.class, area,
                e -> e.getTags().contains(MINION_TAG))) {
            minion.discard();
        }
    }

    // ---- 音效 ----

    @Override
    protected SoundEvent getAmbientSound() {
        return ProtoSounds.NECRO_AMBIENT.get();
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return ProtoSounds.NECRO_HURT.get();
    }

    @Override
    protected SoundEvent getDeathSound() {
        return ProtoSounds.NECRO_DEATH.get();
    }

    /** Boss 声量收到 0.7：压得住场，但不至于每次施法都糊耳朵。 */
    @Override
    protected float getSoundVolume() {
        return 0.7F;
    }

    /** 待机声间隔 400 tick，别一直咕哝。 */
    @Override
    public int getAmbientSoundInterval() {
        return 400;
    }

    @Override
    public boolean removeWhenFarAway(double distance) {
        return false;
    }
}
