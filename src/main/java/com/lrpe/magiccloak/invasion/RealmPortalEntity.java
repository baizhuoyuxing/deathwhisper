package com.lrpe.magiccloak.invasion;

import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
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

    private int gateType = GATE_OVERWORLD;
    private ResourceKey<Level> targetDimension;
    private double targetX;
    private double targetY;
    private double targetZ;

    /** 仅服务端：玩家传送冷却计时。 */
    private final Map<java.util.UUID, Integer> cooldowns = new HashMap<>();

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

    @Override
    public void tick() {
        super.tick();
        if (!(this.level() instanceof ServerLevel serverLevel)) {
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

        // 检测穿过固定横向门平面的玩家（薄垂直平面，而非整个 4×4×4 立方体）
        List<ServerPlayer> players = serverLevel.getEntitiesOfClass(
                ServerPlayer.class, gatePlaneBox());
        for (ServerPlayer player : players) {
            if (!this.cooldowns.containsKey(player.getUUID())) {
                teleportPlayer(serverLevel, player);
                this.cooldowns.put(player.getUUID(), TELEPORT_COOLDOWN);
            }
        }
    }

    /** 跨维度传送玩家到本门配置的目标。 */
    private void teleportPlayer(ServerLevel currentLevel, ServerPlayer player) {
        if (this.targetDimension == null) {
            return;
        }
        ServerLevel targetLevel = currentLevel.getServer().getLevel(this.targetDimension);
        if (targetLevel == null) {
            return;
        }
        Vec3 destination = new Vec3(this.targetX, this.targetY, this.targetZ);
        DimensionTransition transition = new DimensionTransition(
                targetLevel,
                destination,
                Vec3.ZERO,
                player.getYRot(),
                player.getXRot(),
                DimensionTransition.DO_NOTHING);
        player.changeDimension(transition);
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
        // 渲染不依赖门类型，无需同步数据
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
