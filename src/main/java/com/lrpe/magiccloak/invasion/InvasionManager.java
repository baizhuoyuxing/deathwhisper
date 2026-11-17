package com.lrpe.magiccloak.invasion;

import com.lrpe.magiccloak.proto.DimensionTesterProto;
import com.lrpe.magiccloak.proto.ProtoEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.AABB;

/**
 * 系统 B 入侵触发：灵魂进度满后，在主世界生成亡灵潮、开启通往亡灵领域的正式入侵传送门，
 * 并向所有玩家广播入侵开始。
 *
 * <p>亡灵潮混合原版僵尸与模组亡灵傀儡；主传送门为可走入的 {@link RealmPortalEntity}，
 * 同时在亡灵领域 (0,0) 建立配对返回门，落点与门体错开，支持双向正常往返。
 */
public class InvasionManager {

    /** 一波亡灵的数量。 */
    private static final int WAVE_SIZE = 10;
    /** 亡灵在触发点周围生成的最小/最大半径。 */
    private static final double MIN_RADIUS = 5.0;
    private static final double MAX_RADIUS = 10.0;

    public static void trigger(ServerLevel level, BlockPos center) {
        spawnUndeadWave(level, center);
        buildMainPortal(level, center);
        broadcastInvasion(level);
    }

    private static void spawnUndeadWave(ServerLevel level, BlockPos center) {
        for (int i = 0; i < WAVE_SIZE; i++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0;
            double radius = MIN_RADIUS + level.random.nextDouble() * (MAX_RADIUS - MIN_RADIUS);
            int x = center.getX() + (int) (Math.cos(angle) * radius);
            int z = center.getZ() + (int) (Math.sin(angle) * radius);

            BlockPos spawnPos = findGround(level, x, center.getY(), z);
            if (spawnPos == null) {
                continue;
            }
            // 约 1/3 为模组亡灵傀儡，其余为原版僵尸
            if (level.random.nextInt(3) == 0) {
                ProtoEntities.UNDEAD_PUPPET.get().spawn(level, spawnPos, MobSpawnType.EVENT);
            } else {
                EntityType.ZOMBIE.spawn(level, spawnPos, MobSpawnType.EVENT);
            }
        }
    }

    /** 从给定高度向下找固体方块，要求其上两格为空气，返回可站立位置。 */
    private static BlockPos findGround(ServerLevel level, int x, int startY, int z) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos(x, startY, z);
        for (int dy = 0; dy < 8; dy++) {
            BlockPos ground = cursor.setY(startY - dy);
            BlockPos above = ground.above();
            if (level.getBlockState(ground).isSolidRender(level, ground)
                    && level.getBlockState(above).isAir()
                    && level.getBlockState(above.above()).isAir()) {
                return above.immutable();
            }
        }
        return null;
    }

    /**
     * 建立正式入侵传送门：主世界门（进入亡灵领域）+ 亡灵领域 (0,0) 配对返回门。
     * 所有落点均用 Heightmap 取真实地表，并与门体错开 LANDING_OFFSET，避免落地即回弹。
     *
     * <p>public 以便开发者命令（/magiccloak portal）在不依赖自然取魂的情况下直接建立配对门。
     */
    public static void buildMainPortal(ServerLevel overworld, BlockPos center) {
        // 主世界门位置（center 东侧 2 格）
        int gx = center.getX() + 2;
        int gz = center.getZ();
        double gy = RealmPortalEntity.surfaceY(overworld, gx, gz);

        // 落点相对门体在 z 方向错开的整数格数（与 LANDING_OFFSET 对齐）
        int landShift = (int) Math.floor(0.5 + RealmPortalEntity.LANDING_OFFSET);
        double landZ = 0.5 + RealmPortalEntity.LANDING_OFFSET;
        // 返回主世界落点的 y 取自实际落点列（门南侧 landShift 格）
        double backY = RealmPortalEntity.surfaceY(overworld, gx, gz + landShift);

        // 已存在主世界门则不重复创建（防止重复触发）；检测框覆盖 4×4 门体并留余量
        AABB checkBox = new AABB(gx - 2, gy - 1, gz - 2, gx + 3, gy + 5, gz + 3);
        boolean exists = overworld.getEntitiesOfClass(RealmPortalEntity.class, checkBox).stream()
                .anyMatch(portal -> portal.getGateType() == RealmPortalEntity.GATE_OVERWORLD);
        if (exists) {
            return;
        }

        ServerLevel realm = overworld.getServer().getLevel(DimensionTesterProto.UNDEAD_REALM);
        if (realm == null) {
            return;
        }

        // 亡灵领域门位置 (0,0)；进入落点 y 取自实际落点列 (0, landShift)
        double realmGateY = RealmPortalEntity.surfaceY(realm, 0, 0);
        double realmLandY = RealmPortalEntity.surfaceY(realm, 0, landShift);

        // 主世界门：进入亡灵领域，落点 (0.5, realmLandY, landZ)
        RealmPortalEntity overworldGate = new RealmPortalEntity(
                ProtoEntities.REALM_PORTAL.get(), overworld,
                gx + 0.5, gy, gz + 0.5);
        overworldGate.configure(
                RealmPortalEntity.GATE_OVERWORLD,
                DimensionTesterProto.UNDEAD_REALM,
                0.5, realmLandY, landZ);
        overworld.addFreshEntity(overworldGate);

        // 领域门：返回主世界，落点 (gx+0.5, backY, gz+landZ)
        RealmPortalEntity realmGate = new RealmPortalEntity(
                ProtoEntities.REALM_PORTAL.get(), realm,
                0.5, realmGateY, 0.5);
        realmGate.configure(
                RealmPortalEntity.GATE_REALM,
                net.minecraft.world.level.Level.OVERWORLD,
                gx + 0.5, backY, gz + landZ);
        realm.addFreshEntity(realmGate);
    }

    private static void broadcastInvasion(ServerLevel level) {
        Component message = Component.literal("亡语降临：亡灵入侵开始了！")
                .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD);
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            player.displayClientMessage(message, true);
        }
    }
}
