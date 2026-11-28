package com.lrpe.deathwhisper.invasion;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.PushReaction;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 阶段 4 入侵主传送门：入侵期开启、玩家走入其碰撞框即触发跨维度传送，
 * 是主世界与亡灵领域「死寂荒原」之间正式的双向入口。
 *
 * <p>与临时特效 {@link SoulPortalEntity} 不同，本实体持久化写入存档、有固定碰撞框，
 * 目标维度与落点由 NBT 显式携带。两类门（{@link #GATE_OVERWORLD}/{@link #GATE_REALM}）
 * 共用本类与同一渲染器，仅目标不同。玩家落点与门体错开两格，避免落地即被反向传送。
 */
public class RealmPortalEntity extends Entity {

    /** 主世界门：位于主世界，进入亡灵领域。 */
    public static final int GATE_OVERWORLD = 0;
    /** 领域门：位于亡灵领域，返回主世界。 */
    public static final int GATE_REALM = 1;

    /**
     * 落点与门体在 z 方向的错开距离，避免立即回弹。
     * 门体碰撞箱为 4×4（水平半宽 2），落点需落在门碰撞箱（z 最大 2.5）之外并留余量，
     * 故取 4：落点 z=4.5，玩家碰撞箱近端 4.2 仍大于 2.5，不会被门重新捕获。
     */
    public static final double LANDING_OFFSET = 4.0;
    /** 同一玩家在同一门内的传送冷却（tick），双保险。 */
    private static final int TELEPORT_COOLDOWN = 40;

    /**
     * 可进入门平面在 z 方向的半厚度。门体是固定朝向、沿 x 横向展开的薄垂直平面，
     * 玩家只有穿过这个薄平面（而非整个 4×4×4 立方体）才会被传送；
     * 总厚 1.0 保证高速穿过时单个 tick 内也能检测到。
     */
    private static final double PLANE_HALF_THICKNESS = 0.5;
    /** 门平面沿 x 横向展开的半宽（与 4 格宽碰撞箱一致）。 */
    private static final double PLANE_HALF_WIDTH = 2.0;
    /** 门平面高度（与 4 格高碰撞箱一致）。 */
    private static final double PLANE_HEIGHT = 4.0;

    /** 结局收束动画总时长：门体从 1 倍放大到最大，然后吞人（160 tick = 8 秒）。 */
    public static final int COLLAPSE_TICKS = 160;
    /** 收束终点的放大倍数（视觉尺寸从 4 格变成接近 12 格）。 */
    public static final float COLLAPSE_MAX_SCALE = 3.0F;

    /** 收束进度（0 = 正常，越大越接近吞人），同步给客户端供渲染放大。 */
    private static final EntityDataAccessor<Integer> DATA_COLLAPSE =
            SynchedEntityData.defineId(RealmPortalEntity.class, EntityDataSerializers.INT);

    private int gateType = GATE_OVERWORLD;
    private ResourceKey<Level> targetDimension;
    private double targetX;
    private double targetY;
    private double targetZ;

    /** 仅服务端：玩家传送冷却计时。 */
    private final Map<java.util.UUID, Integer> cooldowns = new HashMap<>();

    /** 仅服务端：收束计时；-1 表示尚未开始。 */
    private int collapseTick = -1;

    /** 玩家用《亡语残卷》手动开出的门（通关后），可再次下蹲右键关闭。 */
    private boolean playerMade = false;
    /** 开门玩家；关闭时按此归属回收整对门。 */
    private java.util.UUID ownerUuid;

    public RealmPortalEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    public RealmPortalEntity(EntityType<?> type, Level level, double x, double y, double z) {
        super(type, level);
        this.setPos(x, y, z);
    }

    /** 配置门的目标维度与落点。 */
    public void configure(int gate, ResourceKey<Level> targetDim, double tx, double ty, double tz) {
        this.gateType = gate;
        this.targetDimension = targetDim;
        this.targetX = tx;
        this.targetY = ty;
        this.targetZ = tz;
    }

    public int getGateType() {
        return this.gateType;
    }

    /** 标记为玩家手动开出的门，并记录归属玩家。 */
    public void markPlayerMade(java.util.UUID owner) {
        this.playerMade = true;
        this.ownerUuid = owner;
    }

    public boolean isPlayerMade() {
        return this.playerMade;
    }

    /** 归属玩家；非玩家门返回 {@code null}。 */
    public java.util.UUID getOwnerUuid() {
        return this.ownerUuid;
    }

    /** 开始结局收束：门体逐渐放大，放大到极限时吞掉玩家并自行消失。 */
    public void beginCollapse() {
        if (this.collapseTick < 0) {
            this.collapseTick = 0;
        }
    }

    /** 收束进度 0~1，供渲染器放大门体。 */
    public float collapseProgress() {
        return Math.min(1.0F, this.entityData.get(DATA_COLLAPSE) / (float) COLLAPSE_TICKS);
    }

    private void tickCollapse(ServerLevel serverLevel) {
        this.collapseTick++;
        int shown = Math.min(this.collapseTick, COLLAPSE_TICKS);
        this.entityData.set(DATA_COLLAPSE, shown);

        // 随放大程度向外喷灵魂火，视觉上「越来越撑」
        float progress = this.collapseProgress();
        if (this.collapseTick % 2 == 0) {
            double spread = 1.0 + progress * 2.5;
            serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                    this.getX(), this.getY() + 2.0, this.getZ(),
                    6, spread, 1.6, 0.2, 0.01);
        }

        if (this.collapseTick >= COLLAPSE_TICKS) {
            this.swallowAll(serverLevel);
            EndingSequence.onSwallowed(serverLevel);
            this.discard();
        } else if (this.collapseTick >= COLLAPSE_TICKS / 2 && this.collapseTick % 2 == 0) {
            // 后半程开始「吸」：把附近的玩家一点点拽向门心，让吞噬有过程感
            this.pullPlayers(serverLevel, progress);
        }
    }

    /** 把门附近的玩家按比例拉向门心，形成被卷入的滑动感。 */
    private void pullPlayers(ServerLevel currentLevel, float progress) {
        double gateX = this.getX();
        double gateY = this.getY() + 1.0;
        double gateZ = this.getZ();
        for (ServerPlayer player : currentLevel.getPlayers(ServerPlayer::isAlive)) {
            double dx = gateX - player.getX();
            double dy = gateY - player.getY();
            double dz = gateZ - player.getZ();
            double distSqr = dx * dx + dy * dy + dz * dz;
            if (distSqr > 48.0 * 48.0 || distSqr < 1.0) {
                continue;
            }
            // 越接近终局吸力越强
            double factor = 0.05 + 0.05 * progress;
            player.teleportTo(player.getX() + dx * factor, player.getY() + dy * factor, player.getZ() + dz * factor);
        }
    }

    /** 把当前维度里所有活着的玩家吞回本门配置的目标维度。 */
    private void swallowAll(ServerLevel currentLevel) {
        for (ServerPlayer player : currentLevel.getPlayers(ServerPlayer::isAlive)) {
            teleportEntity(currentLevel, player);
        }
    }

    /**
     * 允许穿过本门的非玩家生物。
     *
     * <p>目前只放行坚守者：它是设计上可被玩家引入亡灵领域、与亡灵法师交战的
     * 「环境级威胁」（伤害放行见 {@code ProtoDamageEvents}）。其他怪物（含 Boss 与
     * 模组亡灵）不自动穿门，避免战斗中被门误传到另一维度、或被入侵门批量搬运。
     * 以后若要开放更多生物，在这里追加判定即可。
     */
    private static boolean isPortalTraveler(Entity entity) {
        return entity instanceof ServerPlayer || entity instanceof Warden;
    }

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel serverLevel)) {
            return;
        }

        // 收束中：只推进放大动画，不再走普通穿门判定（否则玩家会被提前送走）
        if (this.collapseTick >= 0) {
            this.tickCollapse(serverLevel);
            return;
        }

        // 冷却递减
        Iterator<Map.Entry<java.util.UUID, Integer>> it = this.cooldowns.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<java.util.UUID, Integer> entry = it.next();
            int left = entry.getValue() - 1;
            if (left <= 0) {
                it.remove();
            } else {
                entry.setValue(left);
            }
        }

        // 检测穿过固定横向门平面的旅行者：玩家 + 白名单生物（坚守者）。
        // 用薄垂直平面判定，而非整个 4×4×4 立方体。
        List<LivingEntity> travelers = serverLevel.getEntitiesOfClass(
                LivingEntity.class, gatePlaneBox(), RealmPortalEntity::isPortalTraveler);
        for (LivingEntity traveler : travelers) {
            if (!this.cooldowns.containsKey(traveler.getUUID())) {
                teleportEntity(serverLevel, traveler);
                this.cooldowns.put(traveler.getUUID(), TELEPORT_COOLDOWN);
            }
        }
    }

    /** 跨维度传送一个旅行者（玩家或白名单生物）到本门配置的目标。 */
    private void teleportEntity(ServerLevel currentLevel, Entity entity) {
        if (this.targetDimension == null) {
            return;
        }
        ServerLevel targetLevel = currentLevel.getServer().getLevel(this.targetDimension);
        if (targetLevel == null) {
            return;
        }
        double destX = this.targetX;
        double destY = this.targetY;
        double destZ = this.targetZ;
        // 生物没有玩家那样的精确落点需求，给一点水平散开，避免多只挤在同一格。
        if (!(entity instanceof ServerPlayer)) {
            destX += (currentLevel.getRandom().nextDouble() - 0.5) * 1.5;
            destZ += (currentLevel.getRandom().nextDouble() - 0.5) * 1.5;
        }
        Vec3 destination = new Vec3(destX, destY, destZ);
        DimensionTransition transition = new DimensionTransition(
                targetLevel,
                destination,
                Vec3.ZERO,
                entity.getYRot(),
                entity.getXRot(),
                DimensionTransition.DO_NOTHING);
        entity.changeDimension(transition);
    }

    /**
     * 构造可进入的门平面 AABB：固定朝向、沿 x 横向展开（半宽 2）、高 4，
     * 而在 z 方向只取很薄的厚度（±0.5）。玩家只有穿过这个垂直平面才会被传送。
     */
    private AABB gatePlaneBox() {
        return new AABB(
                this.getX() - PLANE_HALF_WIDTH, this.getY(), this.getZ() - PLANE_HALF_THICKNESS,
                this.getX() + PLANE_HALF_WIDTH, this.getY() + PLANE_HEIGHT, this.getZ() + PLANE_HALF_THICKNESS);
    }

    /**
     * 计算指定维度 (0,0) 列的安全地表落点（脚部坐标），用于领域门落点。
     */
    public static double surfaceY(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    /** 取门体所在的方块坐标（供外部建立配对门时参考）。 */
    public BlockPos gateBlockPos() {
        return this.blockPosition();
    }

    @Override
    protected void defineSynchedData(net.minecraft.network.syncher.SynchedEntityData.Builder builder) {
        // 收束进度需要同步：客户端据此放大门体
        builder.define(DATA_COLLAPSE, 0);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        this.gateType = tag.getInt("gate_type");
        if (tag.contains("target_dim")) {
            this.targetDimension = ResourceKey.create(
                    Registries.DIMENSION,
                    ResourceLocation.parse(tag.getString("target_dim")));
        }
        this.targetX = tag.getDouble("target_x");
        this.targetY = tag.getDouble("target_y");
        this.targetZ = tag.getDouble("target_z");
        this.playerMade = tag.getBoolean("player_made");
        if (tag.contains("owner_uuid")) {
            try {
                this.ownerUuid = java.util.UUID.fromString(tag.getString("owner_uuid"));
            } catch (IllegalArgumentException ignored) {
                this.ownerUuid = null;
            }
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putInt("gate_type", this.gateType);
        if (this.targetDimension != null) {
            tag.putString("target_dim", this.targetDimension.location().toString());
        }
        tag.putDouble("target_x", this.targetX);
        tag.putDouble("target_y", this.targetY);
        tag.putDouble("target_z", this.targetZ);
        tag.putBoolean("player_made", this.playerMade);
        if (this.ownerUuid != null) {
            tag.putString("owner_uuid", this.ownerUuid.toString());
        }
    }

    /** 入侵门持久化，重启后仍在。 */
    @Override
    public boolean shouldBeSaved() {
        return true;
    }

    @Override
    public PushReaction getPistonPushReaction() {
        return PushReaction.IGNORE;
    }

    /** 允许玩家走入触发，但不被攻击选取。 */
    @Override
    public boolean isPickable() {
        return false;
    }
}
