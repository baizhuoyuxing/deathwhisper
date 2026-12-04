package com.lrpe.deathwhisper.undead;

import com.lrpe.deathwhisper.invasion.LegionAlliance;
import com.lrpe.deathwhisper.invasion.SoulInvasionState;
import com.lrpe.deathwhisper.invasion.SoulPortalEntity;
import com.lrpe.deathwhisper.invasion.UndeadPuppet;
import com.lrpe.deathwhisper.proto.ProtoEntities;
import com.lrpe.deathwhisper.proto.ProtoItems;
import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.Comparator;
import java.util.List;

/**
 * 「骸骨翼龙」：入侵军团中最小的空中单位，血量 8、攻击 2。
 *
 * <p>行为链（全部在服务端 tick 里跑，不依赖原版寻路）：
 * <ol>
 *   <li><b>锁定</b>：目标选择器沿用军团统一 AI（猎杀附近任意活体、排除同阵营）。</li>
 *   <li><b>叼起</b>：飞到目标身边，用 attack-air 动作把对方叼在喙下
 *       （走原版载具系统 {@code startRiding}，乘客位置由
 *       {@link #getPassengerAttachmentPoint} 固定在胸口前方）。</li>
 *   <li><b>送俘</b>：叼着时始终飞向最近的 {@link UndeadPuppet}；到达后把猎物放在傀儡脚边，
 *       并让双方同时锁定该猎物一起围攻。</li>
 *   <li><b>取魂</b>：若猎物在半路被翼龙自己杀死，它会像傀儡一样在身前召出灵魂传送门，
 *       原地悬停 10 秒后推进全局灵魂进度。</li>
 * </ol>
 *
 * <p>过大或属于 Boss 的目标叼不动（喙会滑），退化成一记俯身啄击。军团盟友不可被攻击。
 */
public class SkeletalPterosaur extends Monster {

    /** 俯身啄击动画时长（tick）：1 秒。 */
    public static final int ATTACK_DURATION = 20;

    /** 叼抓（attack-air）动作时长（tick）：1.6 秒。 */
    public static final int GRAB_DURATION = 32;

    /** 取魂引导时长（tick）：10 秒，与傀儡一致。 */
    public static final int CHANNEL_DURATION = 200;

    /** 叼不动的高度上限（格）。 */
    private static final double CARRY_HEIGHT_LIMIT = 2.2;

    /** 搜索猎物的半径：直径 128 格 ⇒ 半径 64 格。 */
    private static final double PREY_RANGE = 64.0;

    /** 大范围实体扫描的节流间隔（tick），避免每 tick 扫描大体积区域。 */
    private static final int PREY_SCAN_INTERVAL = 10;

    /** 巡航抬升高度（格）：附近没有可攻击目标时，爬升到地形上方这么高再巡航。 */
    private static final double CRUISE_LIFT = 30.0;

    /** 巡航时的高度抖动范围（格），避免整群翼龙飞在同一个平面上。 */
    private static final double CRUISE_JITTER = 4.0;

    /** 低于巡航高度这么多格时，先直着爬升，不再贴地绕圈。 */
    private static final double CRUISE_CLIMB_THRESHOLD = 8.0;

    /** 单段巡航的水平距离范围（格）。 */
    private static final double CRUISE_LEG_MIN = 30.0;
    private static final double CRUISE_LEG_MAX = 60.0;

    /** 搜索傀儡的半径：叼起后要尽量全图找到投放点，取足够大的范围。 */
    private static final double PUPPET_RANGE = 160.0;

    /** 悬停离地高度（格）。 */
    private static final double HOVER_HEIGHT = 1.8;

    /** 每 tick 最大转向角（度）。低速时允许更急转弯，否则转弯半径会大于剩余距离。 */
    private static final float MAX_TURN_RATE = 7.0F;

    /** 到目标距离连续这么久没有缩短，就判定在绕圈并强行对准。 */
    private static final int STALL_TICKS = 40;

    /** 一次栖息的最短/最长时长（tick）。 */
    private static final int PERCH_MIN_TICKS = 120;
    private static final int PERCH_MAX_TICKS = 260;

    /** 起飞后到下一次落地的最短间隔（tick）。 */
    private static final int PERCH_COOLDOWN_MIN = 400;
    private static final int PERCH_COOLDOWN_RAND = 400;

    /** 旧地面阶段使用的叼取数量阈值；落地行为已回退，仅保留常量供死代码注释引用。 */
    private static final int CARRIES_BEFORE_LAND = 2;

    /** 每只翼龙在当前存活周期内最多成功搬运的猎物数；投放/挣脱后改用啄击，不连续叼第二只。 */
    private static final int MAX_SUCCESSFUL_CARRIES = 1;

    /** 强制落地后的地面停留时长（tick），要足够打完一套地面攻击。 */
    private static final int GROUND_FIGHT_MIN_TICKS = 240;
    private static final int GROUND_FIGHT_MAX_TICKS = 360;

    /** 地面啄击距离、主动追击半径与步行速度。 */
    private static final double GROUND_ATTACK_RANGE = 3.4;
    private static final double GROUND_CHASE_RANGE = 14.0;
    private static final double GROUND_WALK_SPEED = 0.13;

    /** 强制落地后附近持续没有可打目标，过这么久提前起飞（tick）。 */
    private static final int GROUND_EMPTY_TAKEOFF_TICKS = 100;

    /**
     * 「已经被叼过一次」的标记，写进生物自身的持久化 NBT。
     * 一只翼龙放手后，其他翼龙不再把它列为猎物，避免同一只羊被反复叼走。
     */
    private static final String TAG_GRABBED = "deathwhisper:pterosaur_grabbed";

    /** 最大压翼侧倾（度）。 */
    private static final float MAX_BANK = 32.0F;

    /** 最大俯仰（度）。 */
    private static final float MAX_PITCH = 18.0F;

    private static final EntityDataAccessor<Boolean> DATA_GRABBING =
            SynchedEntityData.defineId(SkeletalPterosaur.class, EntityDataSerializers.BOOLEAN);

    private static final EntityDataAccessor<Integer> DATA_STRIKE_TICKS =
            SynchedEntityData.defineId(SkeletalPterosaur.class, EntityDataSerializers.INT);

    /** 同步给客户端的侧倾（度），转弯时压翼。 */
    private static final EntityDataAccessor<Float> DATA_BANK =
            SynchedEntityData.defineId(SkeletalPterosaur.class, EntityDataSerializers.FLOAT);

    /** 同步给客户端的俯仰（度），爬升抬头、俯冲低头。 */
    private static final EntityDataAccessor<Float> DATA_PITCH =
            SynchedEntityData.defineId(SkeletalPterosaur.class, EntityDataSerializers.FLOAT);

    /** 是否正落在地面栖息：客户端据此在 idle/walk 与飞行姿态间切换。 */
    private static final EntityDataAccessor<Boolean> DATA_GROUNDED =
            SynchedEntityData.defineId(SkeletalPterosaur.class, EntityDataSerializers.BOOLEAN);

    /** 是否正在地面走动（追击/踱步）：服务端同步，客户端据此摆腿。 */
    private static final EntityDataAccessor<Boolean> DATA_WALKING =
            SynchedEntityData.defineId(SkeletalPterosaur.class, EntityDataSerializers.BOOLEAN);

    /** 喙下叼着的生物（仅服务端有值，客户端靠乘客系统渲染）。 */
    private LivingEntity carried;

    /**
     * 「这个猎物已经被几只翼龙锁定」的全局计数。
     *
     * <p>原来 {@link #lockedByOther} 每判一个候选就扫一遍 88 格内所有翼龙，而目标的
     * {@code NearestAttackableTargetGoal} 会对每个候选实体各调一次 —— 附近实体一多就是
     * O(n²) 的大范围 AABB 查询，一秒钟上千次，这是群体战里掉帧的主要来源。
     *
     * <p>改成在 {@code setTarget} 里加一/减一，判定时 O(1) 查表。键是弱引用，实体被回收
     * 后表项自动消失，不会随着战斗累积。
     */
    private static final java.util.Map<Entity, Integer> CLAIM_COUNT = new java.util.WeakHashMap<>();

    private static void claim(Entity target) {
        if (target != null) {
            CLAIM_COUNT.merge(target, 1, Integer::sum);
        }
    }

    private static void release(Entity target) {
        if (target == null) {
            return;
        }
        Integer n = CLAIM_COUNT.get(target);
        if (n == null || n <= 1) {
            CLAIM_COUNT.remove(target);
        } else {
            CLAIM_COUNT.put(target, n - 1);
        }
    }

    /** 目标变更时同步占用计数；同一目标重复设置不重复计数。 */
    @Override
    public void setTarget(LivingEntity target) {
        LivingEntity old = this.getTarget();
        if (old == target) {
            return;
        }
        super.setTarget(target);
        release(old);
        claim(target);
    }

    /** 实体被移除时归还占用，避免计数残留导致后来的翼龙永远索不到敌。 */
    private void releaseClaimOnRemoval() {
        release(this.getTarget());
    }

    /** 本次搬运已持续的 tick，防止无限叼着不放。 */
    private int carryTicks;

    /** 叼抓动画剩余 tick（只影响动作，不影响逻辑）。 */
    private int grabTicks;

    /** 啄击动画剩余 tick。 */
    private int strikeTicks;

    /** 取魂引导剩余 tick。 */
    private int channelTicks;

    /** 本次引导结束后推进的灵魂点数：普通猎物 1，大型猎物 10。 */
    private int channelSoulValue = 1;

    /** 引导中的灵魂传送门。 */
    private SoulPortalEntity ownedPortal;

    /** 游荡锚点，避免原地打转。 */
    private Vec3 wanderTarget;

    /** 是否已经落在地面栖息（区别于正在降落）。 */
    private boolean perched;

    /** 降落中：正在飞向 {@link #perchSpot}。 */
    private boolean landing;

    /** 栖息落点（脚的位置）。 */
    private Vec3 perchSpot;

    /** 本次栖息剩余 tick。 */
    private int perchTicks;

    /** 距下次允许落地的冷却 tick。 */
    private int perchCooldown = 80;

    /** 地面踱步剩余 tick：这段时间给一个水平速度，触发 walk 动作。 */
    private int shuffleTicks;

    /** 本次降落已持续 tick，超时放弃。 */
    private int landingTicks;

    /** 本次起飞后已成功叼起搬运的生物数，到 {@link #CARRIES_BEFORE_LAND} 强制落地。 */
    private int carryCount;

    /** 已叼满两只：当前搬运结束后强制落地，并在地面主动攻击。 */
    private boolean exhausted;

    /** 地面阶段附近没有可打目标的连续 tick，用于提前起飞。 */
    private int groundEmptyTicks;

    /** 正在送往的傀儡，固定下来避免在两个傀儡之间来回改向。 */
    private UndeadPuppet deliveryPuppet;

    /** 上一次到飞行目标的距离，配合 {@link #STALL_TICKS} 判断是否在绕圈。 */
    private double lastDistToGoal = Double.MAX_VALUE;

    /** 距离长时间不缩短的 tick 计数。 */
    private int stalledTicks;

    public SkeletalPterosaur(EntityType<? extends SkeletalPterosaur> type, Level level) {
        super(type, level);
        this.setNoGravity(true);
    }

    /** 翼龙属性：脆皮、快、伤害低，主要靠搬人与群殴。 */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 8.0)
                .add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.MOVEMENT_SPEED, 0.35)
                .add(Attributes.FOLLOW_RANGE, 128.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.0);
    }

    @Override
    protected int getBaseExperienceReward() {
        return 4;
    }

    /** 必掉一根翼龙硬骨，作为掠空骨爪合成链起点。 */
    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        this.spawnAtLocation(new ItemStack(ProtoItems.PTEROSAUR_BONE.get(), 1));
    }

    @Override
    protected SoundEvent getAmbientSound() {
        return SoundEvents.PHANTOM_AMBIENT;
    }

    /** 空中盘旋时声量压低，避免头顶一直呼啸。 */
    @Override
    protected float getSoundVolume() {
        return 0.45F;
    }

    /** 待机声间隔拉到 500 tick。 */
    @Override
    public int getAmbientSoundInterval() {
        return 500;
    }

    @Override
    protected SoundEvent getHurtSound(DamageSource source) {
        return SoundEvents.PHANTOM_HURT;
    }

    @Override
    protected SoundEvent getDeathSound() {
        return SoundEvents.PHANTOM_DEATH;
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_GRABBING, false);
        builder.define(DATA_STRIKE_TICKS, 0);
        builder.define(DATA_BANK, 0.0F);
        builder.define(DATA_PITCH, 0.0F);
        builder.define(DATA_GROUNDED, false);
        builder.define(DATA_WALKING, false);
    }

    @Override
    protected void registerGoals() {
        // 飞行姿态由 tick 控制，不用原版寻路与近战目标
        this.targetSelector.addGoal(0, new net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal(this));
        this.targetSelector.addGoal(1, new net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal<>(
                this, LivingEntity.class, 10, true, false, this::isValidPrey));
    }

    /** 是否是可猎杀的目标：排除同军团、创造/旁观玩家、已被叼过、以及已被其他翼龙锁定的生物。 */
    private boolean isValidPrey(LivingEntity candidate) {
        boolean grabbed = candidate.getPersistentData().getBoolean(TAG_GRABBED);
        return candidate.isAlive()
                && candidate != this
                // 已叼标记只阻止「重新选中」；自己当前正在打的目标（含刚投放的猎物）放行，
                // 否则原版目标 Goal 的持续判定会把它清掉，地面追击/啄击会断。
                && (!grabbed || candidate == this.getTarget())
                && !this.lockedByOther(candidate)
                && !LegionAlliance.isLegionAlly(this, candidate)
                && !isUntouchablePlayer(candidate);
    }

    /**
     * 目标独占：候选猎物若已是另一只翼龙的目标，本翼龙不再锁定，避免多只挤在同一个
     * 目标上转圈/抢叼。
     *
     * <p>查的是 {@link #CLAIM_COUNT} 这张全局计数表（O(1)），不再做 AABB 扫描；
     * 「已被叼着」的情况由 {@link #isValidPrey} 里的 grabbed 标记单独处理。
     */
    private boolean lockedByOther(LivingEntity prey) {
        if (prey == this.getTarget()) {
            return false;
        }
        Integer n = CLAIM_COUNT.get(prey);
        return n != null && n > 0;
    }

    /** 创造模式与旁观玩家既不能被锁定，也不能被叼走、被打。 */
    private static boolean isUntouchablePlayer(LivingEntity entity) {
        return entity instanceof net.minecraft.world.entity.player.Player player
                && (player.isCreative() || player.isSpectator());
    }

    @Override
    public boolean canAttack(LivingEntity target) {
        return !LegionAlliance.isLegionAlly(this, target)
                && !isUntouchablePlayer(target)
                && !this.lockedByOther(target)
                && super.canAttack(target);
    }

    /** 不攻击同阵营；也不去叼已经叼着的那个。 */
    @Override
    public boolean canAddPassenger(Entity passenger) {
        return this.getPassengers().isEmpty()
                && passenger instanceof LivingEntity
                && passenger != this;
    }

    /** 乘客挂在喙下：胸口前方、略微下垂。 */
    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, net.minecraft.world.entity.EntityDimensions dimensions, float partialTick) {
        Vec3 local = new Vec3(0.0, this.getBbHeight() * 0.72, this.getBbWidth() * 0.62);
        return local.yRot(-this.getYRot() * Mth.DEG_TO_RAD);
    }

    // ==================== 客户端表现 ====================

    /**
     * 飞行权重：落地栖息时为 0（模型回到 idle 站姿，移动时走 walk 摆腿），
     * 空中为 1（展翼飞行）。客户端每帧平滑过渡。
     */
    public float getFlightBlend() {
        return this.entityData.get(DATA_GROUNDED) ? 0.0F : 1.0F;
    }

    /** 是否正在地面走动，供模型补摆腿（移动状态由服务端同步）。 */
    public boolean isShuffling() {
        return this.entityData.get(DATA_WALKING);
    }

    /** 是否正叼着生物（驱动 attack-air 姿态）。 */
    public boolean isGrabbing() {
        return this.entityData.get(DATA_GRABBING);
    }

    /** 啄击进度 0..1，供模型俯身（20Hz 整数 tick 版本，无帧间插值）。 */
    public float getStrikeProgress() {
        int ticks = this.entityData.get(DATA_STRIKE_TICKS);
        if (ticks <= 0) {
            return 0.0F;
        }
        return 1.0F - ticks / (float) ATTACK_DURATION;
    }

    /**
     * 渲染帧用的平滑啄击进度：把当前同步 tick 与 partialTick 合并，
     * 避免 DATA_STRIKE_TICKS 每 tick 跳变导致高帧率下动作一顿一顿。
     */
    public float getStrikeProgress(float partialTick) {
        int ticks = this.entityData.get(DATA_STRIKE_TICKS);
        if (ticks <= 0) {
            return 0.0F;
        }
        float progress = 1.0F - (ticks - partialTick) / (float) ATTACK_DURATION;
        return Mth.clamp(progress, 0.0F, 1.0F);
    }

    /** 侧倾角度（度），渲染器用来压翼转身。 */
    public float getBankDeg() {
        return this.entityData.get(DATA_BANK);
    }

    /** 俯仰角度（度），渲染器用来抬头/低头。 */
    public float getPitchDeg() {
        return this.entityData.get(DATA_PITCH);
    }

    // ==================== 服务端行为 ====================

    @Override
    public void aiStep() {
        super.aiStep();
        if (this.level().isClientSide) {
            return;
        }
        this.tickPterosaurBehaviour();
    }

    @Override
    public void tick() {
        super.tick();
        if (this.level().isClientSide) {
            return;
        }
        // 无重力飞行单位：任何下落距离都不累积，避免贴地/被击退后摔死
        this.fallDistance = 0.0F;
        if (this.perchCooldown > 0) {
            this.perchCooldown--;
        }
        if (this.grabTicks > 0) {
            this.grabTicks--;
            // 水生处决没有乘客，动作播完就收起叼抓姿态
            if (this.grabTicks == 0 && this.carried == null) {
                this.entityData.set(DATA_GRABBING, false);
            }
        }
        if (this.strikeTicks > 0) {
            this.strikeTicks--;
            this.entityData.set(DATA_STRIKE_TICKS, this.strikeTicks);
        }
        // 乘客被外力卸下（如被其他生物挤掉）就同步状态
        if (this.carried != null && (this.carried.getVehicle() != this || !this.carried.isAlive())) {
            this.carried = null;
            this.entityData.set(DATA_GRABBING, false);
        }
    }

    /** 主循环：引导 > 送俘 > 抓捕 > 游荡。 */
    private void tickPterosaurBehaviour() {
        // 取魂引导期间原地悬停，不再移动
        if (this.channelTicks > 0) {
            this.channelTicks--;
            this.getNavigation().stop();
            this.setDeltaMovement(this.getDeltaMovement().scale(0.5));
            this.holdHoverHeight();
            if (this.channelTicks <= 0) {
                this.completeChanneling();
            }
            return;
        }

        if (this.carried != null) {
            this.tickCarrying();
            return;
        }

        LivingEntity target = this.getTarget();
        // TAG_GRABBED / 目标独占只作用于「重新索敌」；已经在打的当前目标
        // （例如刚投放到傀儡脚边的猎物）不能因此被清空。
        if (target != null && (!target.isAlive()
                || LegionAlliance.isLegionAlly(this, target)
                || isUntouchablePlayer(target))) {
            this.setTarget(null);
            target = null;
        }
        if (target == null && this.tickCount % PREY_SCAN_INTERVAL == 0) {
            target = this.findPrey();
            if (target != null) {
                this.setTarget(target);
            }
        }

        if (target != null) {
            boolean aquatic = isAquatic(target);
            if (aquatic) {
                // 水生目标：直接俯冲进水里追，不在水面上盘旋
                this.diveToward(target);
            } else {
                this.glideTo(target.getEyePosition(), 0.9);
                this.getLookControl().setLookAt(target, 30.0F, 30.0F);
            }
            double dist = this.distanceTo(target);
            double grabReach = aquatic ? 3.4 : 2.6;
            if (dist < grabReach && this.tryGrab(target)) {
                return;
            }
            if (!aquatic && dist < 2.4 && this.strikeTicks <= 0) {
                this.strike(target);
            }
            return;
        }

        // 无目标：大范围自由巡航（已按要求回退落地栖息/地面攻击）
        this.roamFreely();
    }

    /** 找一块附近的地表作为栖息点并开始降落；找不到就继续飞。 */
    private boolean startLanding() {
        if (!(this.level() instanceof ServerLevel level)) {
            return false;
        }
        for (int attempt = 0; attempt < 8; attempt++) {
            int tx = Mth.floor(this.getX() + (this.random.nextDouble() * 16.0 - 8.0));
            int tz = Mth.floor(this.getZ() + (this.random.nextDouble() * 16.0 - 8.0));
            int gy = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, tx, tz);
            BlockPos feet = new BlockPos(tx, gy, tz);
            if (level.noCollision(ProtoEntities.SKELETAL_PTEROSAUR.get().getSpawnAABB(tx + 0.5, gy, tz + 0.5))
                    && level.getBlockState(feet.below()).isSolidRender(level, feet.below())) {
                this.perchSpot = new Vec3(tx + 0.5, gy, tz + 0.5);
                this.landing = true;
                this.landingTicks = 0;
                this.wanderTarget = null;
                return true;
            }
        }
        return false;
    }

    /**
     * 降落阶段：独立的下降控制。
     *
     * <p>不能用 {@link #glideTo}——那条路径里有 {@link #holdHoverHeight()} 的
     * 「离地至少 1.8 格」托底，会把翼龙永远托在地面上方，落不下来。
     * 这里水平先对齐落点、同时匀速下压，接触地面即切换栖息。
     */
    private void tickLanding() {
        if (this.perchSpot == null) {
            this.landing = false;
            this.roamFreely();
            return;
        }
        if (++this.landingTicks > 400) {
            // 落点被占/地形挡了就放弃，回去继续飞
            this.abortPerch();
            return;
        }

        double dx = this.perchSpot.x - this.getX();
        double dz = this.perchSpot.z - this.getZ();
        double dy = this.perchSpot.y - this.getY();
        double horiz = Math.sqrt(dx * dx + dz * dz);

        double hx = horiz > 0.05 ? dx / horiz : 0.0;
        double hz = horiz > 0.05 ? dz / horiz : 0.0;
        // 水平速度随距离收油，竖直恒定下压（不再被地形托起）
        double hSpeed = Math.min(0.3, Math.max(0.03, horiz * 0.05));
        double vSpeed = -0.16;
        this.setDeltaMovement(hx * hSpeed, vSpeed, hz * hSpeed);

        // 机头与俯仰同步：落地前垂头看地面
        float wantYaw = horiz > 0.05
                ? (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F
                : this.getYRot();
        float dYaw = Mth.wrapDegrees(wantYaw - this.getYRot());
        this.setYRot(this.getYRot() + Mth.clamp(dYaw, -14.0F, 14.0F));
        this.setYHeadRot(this.getYRot());
        this.setYBodyRot(this.getYRot());
        this.entityData.set(DATA_BANK,
                Mth.lerp(0.3F, this.entityData.get(DATA_BANK),
                        Mth.clamp(-dYaw * 0.8F, -MAX_BANK, MAX_BANK)));
        this.entityData.set(DATA_PITCH,
                Mth.lerp(0.25F, this.entityData.get(DATA_PITCH), 16.0F));

        // 落地判定：水平 1.2 格内且几乎贴地
        if (horiz < 1.2 && dy <= 0.35) {
            this.landing = false;
            this.perched = true;
            int min = this.exhausted ? GROUND_FIGHT_MIN_TICKS : PERCH_MIN_TICKS;
            int max = this.exhausted ? GROUND_FIGHT_MAX_TICKS : PERCH_MAX_TICKS;
            this.perchTicks = min + this.random.nextInt(max - min);
            this.shuffleTicks = 0;
            this.groundEmptyTicks = 0;
            this.landingTicks = 0;
            this.setPos(this.perchSpot.x, this.perchSpot.y, this.perchSpot.z);
            this.setDeltaMovement(Vec3.ZERO);
            this.entityData.set(DATA_GROUNDED, true);
            this.setWalking(false);
            this.entityData.set(DATA_BANK, 0.0F);
            this.entityData.set(DATA_PITCH, 0.0F);
            this.playSound(SoundEvents.PHANTOM_FLAP, 0.35F, 0.8F);
        }
    }

    /**
     * 地面阶段：自然栖息时站定播 idle、偶尔踱步；叼满两只强制落地后，
     * 会主动走向附近猎物并啄击，让落地攻击真正可用。停留到时或附近长期无猎物则起飞。
     */
    private void tickGrounded(LivingEntity target) {
        this.getNavigation().stop();
        this.entityData.set(DATA_BANK, 0.0F);
        this.entityData.set(DATA_PITCH, 0.0F);

        if (this.perchTicks <= 0) {
            this.takeOff();
            return;
        }
        this.perchTicks--;

        double dist = target == null ? Double.MAX_VALUE : this.distanceTo(target);
        boolean aquatic = target != null && isAquatic(target);
        boolean hasChaseTarget = target != null && target.isAlive() && !aquatic
                && dist <= GROUND_CHASE_RANGE;

        if (this.exhausted) {
            if (hasChaseTarget || dist <= GROUND_ATTACK_RANGE + 0.6) {
                this.groundEmptyTicks = 0;
            } else if (++this.groundEmptyTicks >= GROUND_EMPTY_TAKEOFF_TICKS) {
                // 落地后周围一直没东西可打，不傻站一整轮，提前回去飞行巡逻
                this.takeOff();
                return;
            }
        }

        if (hasChaseTarget) {
            double dx = target.getX() - this.getX();
            double dz = target.getZ() - this.getZ();
            float wantYaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
            float dYaw = Mth.wrapDegrees(wantYaw - this.getYRot());
            this.setYRot(this.getYRot() + Mth.clamp(dYaw, -25.0F, 25.0F));
            this.yRotO = this.getYRot();
            this.setYHeadRot(this.getYRot());
            this.setYBodyRot(this.getYRot());

            if (dist <= GROUND_ATTACK_RANGE) {
                // 贴脸：收住脚步啄击，啄的瞬间给一点前扑位移
                this.setDeltaMovement(Vec3.ZERO);
                this.setWalking(false);
                if (this.strikeTicks <= 0) {
                    this.strike(target);
                    float rot = this.getYRot() * Mth.DEG_TO_RAD;
                    this.setDeltaMovement(-Mth.sin(rot) * 0.16, 0.0, Mth.cos(rot) * 0.16);
                }
            } else {
                double horiz = Math.sqrt(dx * dx + dz * dz);
                if (horiz > 0.01) {
                    this.setDeltaMovement(dx / horiz * GROUND_WALK_SPEED, 0.0,
                            dz / horiz * GROUND_WALK_SPEED);
                }
                this.setWalking(true);
            }
            this.snapToGround();
            return;
        }

        // 无近敌：站定播 idle，偶尔转身踱几步播 walk
        if (this.shuffleTicks <= 0 && this.perchTicks % 55 == 0 && this.random.nextBoolean()) {
            this.shuffleTicks = 26;
            this.setYRot(this.getYRot() + (this.random.nextFloat() * 50.0F - 25.0F));
            this.yRotO = this.getYRot();
            this.setYHeadRot(this.getYRot());
            this.setYBodyRot(this.getYRot());
        }

        if (this.shuffleTicks > 0) {
            this.shuffleTicks--;
            float rot = this.getYRot() * Mth.DEG_TO_RAD;
            this.setDeltaMovement(-Mth.sin(rot) * 0.07, 0.0, Mth.cos(rot) * 0.07);
            this.setWalking(true);
        } else {
            this.setDeltaMovement(Vec3.ZERO);
            this.setWalking(false);
        }
        this.snapToGround();
    }

    /** 地面移动时把 Y 吸附到地表，避免无重力设置下在坡边悬空或钻进方块。 */
    private void snapToGround() {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        int tx = Mth.floor(this.getX());
        int tz = Mth.floor(this.getZ());
        int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, tx, tz);
        if (Math.abs(this.getY() - groundY) <= 1.2) {
            this.setPos(this.getX(), groundY, this.getZ());
        }
    }

    private void setWalking(boolean walking) {
        if (this.entityData.get(DATA_WALKING) != walking) {
            this.entityData.set(DATA_WALKING, walking);
        }
    }

    /** 地面阶段结束：清掉强制落地计数并起飞。 */
    private void takeOff() {        this.abortPerch();
        this.exhausted = false;
        this.carryCount = 0;
        this.groundEmptyTicks = 0;
        this.setWalking(false);
        this.setDeltaMovement(0.0, 0.45, 0.0);
    }

    /** 中断栖息/降落回到飞行状态（起飞、降落超时或自然栖息被打断时调用）。 */
    private void abortPerch() {
        this.perched = false;
        this.landing = false;
        this.perchSpot = null;
        this.shuffleTicks = 0;
        this.perchTicks = 0;
        this.groundEmptyTicks = 0;
        this.setWalking(false);
        this.perchCooldown = PERCH_COOLDOWN_MIN + this.random.nextInt(PERCH_COOLDOWN_RAND);
        this.entityData.set(DATA_GROUNDED, false);
    }

    /**
     * 自由巡航：附近没有可攻击目标时，先爬升到地形上方 {@link #CRUISE_LIFT} 格，
     * 再每次挑一个 30–60 格外的落点飞过去，到了再换下一个（随机换向、随机高度抖动）。
     *
     * <p>巡航期间不锁死航线：每 {@link #PREY_SCAN_INTERVAL} tick 扫一次
     * 直径 128 格内的活体，一旦出现猎物立刻中止巡航转入追击。
     *
     * <p>早期版本把翼龙拴在出生点附近的小圈里盘旋，看起来像被看不见的绳子拽着；
     * 现在它自己在大范围里换方向，巡逻感更像真正的空中猎手。
     */
    private void roamFreely() {
        double cruiseY = this.cruiseAltitude();
        if (this.wanderTarget == null
                || this.distanceToSqr(this.wanderTarget) < 100.0
                || Math.abs(this.wanderTarget.y - cruiseY) > CRUISE_CLIMB_THRESHOLD) {
            double angle = this.random.nextDouble() * Math.PI * 2.0;
            double radius = CRUISE_LEG_MIN + this.random.nextDouble() * (CRUISE_LEG_MAX - CRUISE_LEG_MIN);
            int tx = Mth.floor(this.getX() + Math.cos(angle) * radius);
            int tz = Mth.floor(this.getZ() + Math.sin(angle) * radius);
            int groundY;
            if (this.level() instanceof ServerLevel level) {
                groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, tx, tz);
            } else {
                groundY = Mth.floor(this.getY());
            }
            // 巡航高度：地形之上 30 格，再加 0~4 格抖动，让整群翼龙不在同一平面上
            double ty = groundY + CRUISE_LIFT + this.random.nextDouble() * CRUISE_JITTER;
            this.wanderTarget = new Vec3(tx + 0.5, ty, tz + 0.5);
        }
        // 低于巡航高度太多就先垂直爬升，别贴着地面一路绕过去
        if (this.getY() < cruiseY - CRUISE_CLIMB_THRESHOLD) {
            this.climbToCruise(cruiseY);
            return;
        }
        this.glideTo(this.wanderTarget, 0.85);
    }

    /** 当前所在位置的地表之上 {@link #CRUISE_LIFT} 格，即本次巡航的目标高度。 */
    private double cruiseAltitude() {
        if (this.level() instanceof ServerLevel level) {
            int x = Mth.floor(this.getX());
            int z = Mth.floor(this.getZ());
            int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            return groundY + CRUISE_LIFT;
        }
        return this.getY();
    }

    /** 垂直爬升到巡航高度：保留少量水平惯性，抬头，不参与水平寻点。 */
    private void climbToCruise(double cruiseY) {
        Vec3 v = this.getDeltaMovement();
        double vy = Mth.clamp((cruiseY - this.getY()) * 0.05, 0.05, 0.32);
        this.setDeltaMovement(v.x * 0.85, vy, v.z * 0.85);
        // 抬头：沿用 glideTo 的符号约定，爬升时俯仰取负值
        this.entityData.set(DATA_PITCH,
                Mth.lerp(0.3F, this.entityData.get(DATA_PITCH), -MAX_PITCH * 0.8F));
        this.entityData.set(DATA_BANK,
                Mth.lerp(0.3F, this.entityData.get(DATA_BANK), 0.0F));
    }

    /** 叼着猎物时的飞行速度（格/tick，约 7 格/秒），比空载略慢，保证叼得稳、到得了。 */
    private static final double CARRY_SPEED = 0.34;

    /** 叼着猎物：立刻直线飞向最近的傀儡，到达后放下并让双方一起动手。 */
    private void tickCarrying() {
        this.carryTicks++;
        this.entityData.set(DATA_GRABBING, true);

        // 目标傀儡固定到送达为止：中途换目标会让翼龙来回改向、原地兜圈
        if (this.deliveryPuppet != null && !this.deliveryPuppet.isAlive()) {
            this.deliveryPuppet = null;
        }
        if (this.deliveryPuppet == null) {
            this.deliveryPuppet = this.findNearestPuppet();
        }

        UndeadPuppet puppet = this.deliveryPuppet;
        if (puppet != null) {
            double px = puppet.getX();
            double py = puppet.getY() + 1.1;
            double pz = puppet.getZ();

            double dx = px - this.getX();
            double dy = py - (this.getY() + this.getBbHeight() * 0.5);
            double dz = pz - this.getZ();
            double horiz = Math.sqrt(dx * dx + dz * dz);

            // 到位：水平 2.8 格内、高度差不超过 4 格就直接投放
            if (horiz <= 2.8 && Math.abs(dy) <= 4.0) {
                this.deliveryPuppet = null;
                this.deliverTo(puppet);
                return;
            }

            // 直线位移：速度向量直接指向傀儡，不再走「限速转向 + 平滑加速」，
            // 那套在近距离会因为转弯半径大于剩余距离而绕成一个圈。
            double dist = Math.sqrt(dx * dx + dy * dy + dz * dz);
            double speed = Math.min(CARRY_SPEED, 0.12 + dist * 0.05);
            double vx = dx / dist * speed;
            double vy = Mth.clamp(dy / dist * speed + dy * 0.02, -0.22, 0.28);
            double vz = dz / dist * speed;
            this.setDeltaMovement(vx, vy, vz);

            // 机头即时对准飞行方向（搬运时允许急转），侧倾只作视觉表现
            float wantYaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
            float dYaw = Mth.wrapDegrees(wantYaw - this.getYRot());
            this.setYRot(this.getYRot() + Mth.clamp(dYaw, -20.0F, 20.0F));
            this.setYHeadRot(this.getYRot());
            this.setYBodyRot(this.getYRot());
            float bank = Mth.lerp(0.3F, this.entityData.get(DATA_BANK),
                    Mth.clamp(-dYaw * 0.9F, -MAX_BANK, MAX_BANK));
            this.entityData.set(DATA_BANK, bank);
            this.entityData.set(DATA_PITCH,
                    Mth.clamp((float) (Mth.atan2(-dy, Math.max(horiz, 1.0)) * 180.0 / Math.PI) * 0.7F,
                            -MAX_PITCH, MAX_PITCH));

            // 贴地保护：别一头扎进傀儡脚下的方块
            this.holdCarryHeight();

            // 叼太久（地形卡住等异常）直接就地放下
            if (this.carryTicks > 600) {
                this.deliveryPuppet = null;
                this.releasePrey(false);
            }
            return;
        }

        // 全图都没有傀儡：叼着向前直飞一段，再放下转为普通攻击
        if (this.carryTicks > 200) {
            this.releasePrey(true);
            return;
        }
        float rot = this.getYRot() * Mth.DEG_TO_RAD;
        this.setDeltaMovement(-Mth.sin(rot) * CARRY_SPEED, 0.02, Mth.cos(rot) * CARRY_SPEED);
    }

    /** 搬运时的贴地保护：最低保持在地表上方 1.2 格。 */
    private void holdCarryHeight() {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        int x = Mth.floor(this.getX());
        int z = Mth.floor(this.getZ());
        int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        double minY = groundY + 1.2;
        if (this.getY() < minY) {
            this.setPos(this.getX(), minY, this.getZ());
            Vec3 v = this.getDeltaMovement();
            if (v.y < 0.0) {
                this.setDeltaMovement(v.x, 0.0, v.z);
            }
        }
    }

    /** 在附近找一只可叼的活体。 */
    private LivingEntity findPrey() {
        List<LivingEntity> list = this.level().getEntitiesOfClass(
                LivingEntity.class, this.getBoundingBox().inflate(PREY_RANGE),
                e -> this.isValidPrey(e) && e.getVehicle() == null);
        list.sort(Comparator.comparingDouble(this::distanceToSqr));
        return list.isEmpty() ? null : list.get(0);
    }

    private UndeadPuppet findNearestPuppet() {
        List<UndeadPuppet> list = this.level().getEntitiesOfClass(
                UndeadPuppet.class, this.getBoundingBox().inflate(PUPPET_RANGE), Entity::isAlive);
        list.sort(Comparator.comparingDouble(this::distanceToSqr));
        return list.isEmpty() ? null : list.get(0);
    }

    /** 尝试叼起；水生生物直接处决，目标太大或属于 Boss 时返回 false 交给啄击分支。 */
    private boolean tryGrab(LivingEntity target) {
        // 鱼、乌贼等水生目标：俯冲进水里一口咬死，不走搬运（也没法把它叼去傀儡处）
        if (isAquatic(target)) {
            this.grabTicks = GRAB_DURATION;
            this.entityData.set(DATA_GRABBING, true);
            this.playSound(SoundEvents.PHANTOM_BITE, 0.5F, 1.2F);
            target.hurt(this.damageSources().mobAttack(this), Float.MAX_VALUE);
            return true;
        }
        if (this.carried != null || !this.getPassengers().isEmpty()
                || this.carryCount >= MAX_SUCCESSFUL_CARRIES) {
            // 硬状态保护：喙下已有乘客，或本只翼龙已经完成过一次搬运，都不能再抓。
            return false;
        }
        if (target.getPersistentData().getBoolean(TAG_GRABBED)) {
            // 已投放过的同一只猎物不再重复叼取；其他新目标也受单次搬运上限约束。
            return false;
        }
        if (target.getBbHeight() > CARRY_HEIGHT_LIMIT
                || target instanceof BlackguardTitan
                || target instanceof Necromancer) {
            return false;
        }
        if (!target.startRiding(this, true)) {
            return false;
        }
        // 打上「已被叼过」的标记：其他翼龙从此不再锁定它
        target.getPersistentData().putBoolean(TAG_GRABBED, true);
        this.carried = target;
        this.carryTicks = 0;
        this.carryCount++;
        this.grabTicks = GRAB_DURATION;
        this.entityData.set(DATA_GRABBING, true);
        this.playSound(SoundEvents.PHANTOM_FLAP, 0.45F, 1.1F);
        return true;
    }

    /** 把猎物扔在傀儡脚边，并让傀儡与翼龙一起锁定它。 */
    private void deliverTo(UndeadPuppet puppet) {
        LivingEntity prey = this.carried;
        this.releasePrey(false);
        if (prey == null || !prey.isAlive()) {
            return;
        }
        double angle = Math.toRadians(puppet.getYRot() + 90.0F);
        double dx = Math.cos(angle) * 1.2;
        double dz = Math.sin(angle) * 1.2;
        prey.teleportTo(puppet.getX() + dx, puppet.getY(), puppet.getZ() + dz);
        prey.setDeltaMovement(0.0, 0.0, 0.0);
        puppet.setTarget(prey);
        this.setTarget(prey);
        this.playSound(SoundEvents.PHANTOM_AMBIENT, 0.4F, 1.4F);
    }

    /** 放下猎物。{@code keepTarget} 为真时翼龙继续追着它打。 */
    private void releasePrey(boolean keepTarget) {
        LivingEntity prey = this.carried;
        this.carried = null;
        this.deliveryPuppet = null;
        this.entityData.set(DATA_GRABBING, false);
        if (prey == null) {
            return;
        }
        prey.stopRiding();
        prey.setDeltaMovement(0.0, -0.3, 0.0);
        if (keepTarget && prey.isAlive()) {
            this.setTarget(prey);
        }
    }

    /** 俯身啄击：播动作并立刻结算一次近战伤害。 */
    private void strike(LivingEntity target) {
        this.strikeTicks = ATTACK_DURATION;
        this.entityData.set(DATA_STRIKE_TICKS, ATTACK_DURATION);
        this.doHurtTarget(target);
    }

    /** 水生猎物：鱼类/乌贼/海豚/守卫者/美西螈这一类。 */
    private static boolean isAquatic(LivingEntity target) {
        return target instanceof net.minecraft.world.entity.animal.WaterAnimal
                || target instanceof net.minecraft.world.entity.monster.Guardian
                || target instanceof net.minecraft.world.entity.animal.axolotl.Axolotl;
    }

    /**
     * 俯冲追击水生目标：速度向量直指目标（允许进入水面以下），
     * 不做地表高度托底，否则会被高度图按在水面上方盘旋。
     */
    private void diveToward(LivingEntity target) {
        Vec3 self = this.position().add(0.0, this.getBbHeight() * 0.5, 0.0);
        Vec3 delta = target.getEyePosition().subtract(self);
        double dist = delta.length();
        if (dist > 1.0E-4) {
            double speed = 0.42;
            this.setDeltaMovement(delta.scale(speed / dist));
        }

        float wantYaw = (float) (Mth.atan2(delta.z, delta.x) * (180.0 / Math.PI)) - 90.0F;
        float dYaw = Mth.wrapDegrees(wantYaw - this.getYRot());
        this.setYRot(this.getYRot() + Mth.clamp(dYaw, -18.0F, 18.0F));
        this.setYHeadRot(this.getYRot());
        this.setYBodyRot(this.getYRot());

        float bank = Mth.lerp(0.3F, this.entityData.get(DATA_BANK),
                Mth.clamp(-dYaw * 0.9F, -MAX_BANK, MAX_BANK));
        this.entityData.set(DATA_BANK, bank);
        this.entityData.set(DATA_PITCH,
                Mth.clamp((float) (Mth.atan2(-delta.y,
                        Math.max(Math.sqrt(delta.x * delta.x + delta.z * delta.z), 1.0))
                        * 180.0 / Math.PI) * 0.8F, -MAX_PITCH, MAX_PITCH));
    }

    /**
     * 滑翔式飞行控制：不再朝目标直线加速，而是「先减速、再转向、后加速」。
     *
     * <p>三件事让它看起来不像被绳子拽着走：
     * <ul>
     *   <li><b>限速转向</b>：偏航角每 tick 最多转 {@link #MAX_TURN_RATE} 度，远处目标先绕过去，
     *       不会原地「啪」地甩头；</li>
     *   <li><b>压翼侧倾</b>：侧倾角与转向速率成正比（转弯压翼、直线回正），同步给渲染器；</li>
     *   <li><b>抬头低头</b>：俯仰角跟随高度差（爬升抬头、俯冲低头），并叠加一点上下浮动。</li>
     * </ul>
     *
     * <p><b>不会原地兜圈</b>：转弯半径 = 速度 ÷ 角速度，速度太快时半径会大于剩余距离，
     * 于是绕目标转一辈子。这里先按剩余距离倒推允许的速度上限（半径不超过距离的 55%），
     * 再按实际速度放宽转向角（飞慢时能掉头）；另有 {@link #STALL_TICKS} 看门狗，
     * 距离连续 40 tick 不缩短就直接对准目标。
     */
    private void glideTo(Vec3 goal, double speed) {
        Vec3 self = this.position().add(0.0, this.getBbHeight() * 0.5, 0.0);
        Vec3 delta = goal.subtract(self);
        double horiz = Math.sqrt(delta.x * delta.x + delta.z * delta.z);
        double dist = delta.length();

        if (dist < 0.08) {
            // 已到点：收油悬停，避免在目标点上抖动
            this.setDeltaMovement(this.getDeltaMovement().scale(0.6));
            return;
        }

        // 1) 位移直接沿「当前位置 → 目标」的向量，近距自动减速。
        //    旧实现只给前向速度、靠限速转向间接逼近，转弯半径大于到达半径时
        //    会稳定绕圈；速度向量直指目标后，切向分量每 tick 都被纠正。
        double throttle = speed * Mth.clamp(dist / 6.0, 0.22, 1.0);
        Vec3 want = delta.scale(throttle / dist);
        Vec3 velocity = this.getDeltaMovement();
        this.setDeltaMovement(velocity.lerp(want, 0.45));

        // 2) 机头快速对准目标方向（飞行单位允许急转），侧倾只作表现
        float wantYaw = (float) (Mth.atan2(delta.z, delta.x) * (180.0 / Math.PI)) - 90.0F;
        float dYaw = Mth.wrapDegrees(wantYaw - this.getYRot());
        float turn = Mth.clamp(dYaw, -22.0F, 22.0F);
        this.setYRot(this.getYRot() + turn);
        this.setYHeadRot(this.getYRot());
        this.setYBodyRot(this.getYRot());

        float bankTarget = Mth.clamp(-dYaw * 0.7F, -MAX_BANK, MAX_BANK);
        this.entityData.set(DATA_BANK,
                Mth.lerp(0.3F, this.entityData.get(DATA_BANK), bankTarget));

        // 3) 俯仰跟随高度差
        float wantPitch = (float) (Mth.atan2(-delta.y, Math.max(horiz, 1.0)) * (180.0 / Math.PI));
        wantPitch = Mth.clamp(wantPitch * 0.8F, -MAX_PITCH, MAX_PITCH);
        this.entityData.set(DATA_PITCH,
                Mth.lerp(0.25F, this.entityData.get(DATA_PITCH), wantPitch));

        this.holdHoverHeight();
    }

    /** 低空巡航：沿当前朝向前方 8 格飞，用于没有明确目标时保持飞行姿态。 */
    private void cruise(double speed) {
        float rot = this.getYRot() * Mth.DEG_TO_RAD;
        Vec3 ahead = this.position().add(-Mth.sin(rot) * 8.0, -1.0, Mth.cos(rot) * 8.0);
        this.glideTo(ahead, speed);
    }

    /** 不低于地表 {@link #HOVER_HEIGHT} 格，避免钻进地里。 */
    private void holdHoverHeight() {
        if (!(this.level() instanceof ServerLevel level)) {
            return;
        }
        int x = Mth.floor(this.getX());
        int z = Mth.floor(this.getZ());
        int groundY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        double minY = groundY + HOVER_HEIGHT;
        if (this.getY() < minY) {
            this.setPos(this.getX(), minY, this.getZ());
            Vec3 v = this.getDeltaMovement();
            if (v.y < 0.0) {
                this.setDeltaMovement(v.x, 0.0, v.z);
            }
        }
    }

    // ==================== 取魂 ====================

    /** 击杀后开始引导：在身前召出灵魂传送门，悬停 10 秒。
     *
     * @param soulValue 本次引导结束后推进的灵魂点数（普通 1，大型 10）
     */
    public void beginChanneling(int soulValue) {
        if (this.channelTicks > 0 || this.carried != null || !(this.level() instanceof ServerLevel level)) {
            return;
        }
        this.channelSoulValue = Math.max(1, soulValue);
        float rot = this.getYRot() * Mth.DEG_TO_RAD;
        double dx = -Mth.sin(rot) * 1.6;
        double dz = Mth.cos(rot) * 1.6;
        SoulPortalEntity portal = new SoulPortalEntity(
                ProtoEntities.SOUL_PORTAL.get(), level,
                this.getX() + dx, this.getY() + 0.6, this.getZ() + dz);
        portal.setLifetime(CHANNEL_DURATION);
        level.addFreshEntity(portal);
        this.ownedPortal = portal;
        this.channelTicks = CHANNEL_DURATION;
        this.grabTicks = 0;
        this.entityData.set(DATA_GRABBING, false);
        // 引导会悬停抬高：必须退出地面栖息/踱步状态，否则引导结束后仍按地面模式
        // 在半空播放 walk（看起来就是“浮空走路”）。同时结束本轮叼两只强制落地周期。
        this.perched = false;
        this.landing = false;
        this.perchSpot = null;
        this.perchTicks = 0;
        this.shuffleTicks = 0;
        this.groundEmptyTicks = 0;
        this.exhausted = false;
        this.carryCount = 0;
        this.entityData.set(DATA_GROUNDED, false);
        this.setWalking(false);
        this.setTarget(null);
        this.getNavigation().stop();
    }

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
                com.lrpe.deathwhisper.invasion.InvasionManager.trigger(level, this.blockPosition());
            }
        }
        this.channelSoulValue = 1;
    }

    /** 死亡或消失时放下猎物、收起传送门。 */
    @Override
    public void remove(Entity.RemovalReason reason) {
        this.releaseClaimOnRemoval();
        if (!this.level().isClientSide) {
            if (this.carried != null) {
                LivingEntity prey = this.carried;
                this.carried = null;
                prey.stopRiding();
            }
            if (this.ownedPortal != null) {
                if (this.ownedPortal.isAlive()) {
                    this.ownedPortal.discard();
                }
                this.ownedPortal = null;
            }
        }
        super.remove(reason);
    }

    /** 飞行单位不吃摔落伤害（落地栖息、被击落都不摔死）。 */
    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    /** 受伤太重会把嘴松开，给猎物一次逃命机会。 */
    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean hurt = super.hurt(source, amount);
        if (hurt && this.carried != null && this.random.nextFloat() < 0.35F) {
            this.releasePrey(true);
        }
        // 自然栖息时挨打立刻起飞；叼满两只的强制地面阶段则留下来反击
        if (hurt && this.perched && !this.exhausted) {
            this.abortPerch();
            this.setDeltaMovement(0.0, 0.45, 0.0);
        }
        if (hurt && this.perched && this.exhausted
                && source.getEntity() instanceof LivingEntity attacker
                && this.getTarget() == null) {
            this.setTarget(attacker);
        }
        return hurt;
    }
}
