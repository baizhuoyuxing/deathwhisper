package com.lrpe.magiccloak.invasion;

import com.lrpe.magiccloak.realm.RealmDimensions;
import com.lrpe.magiccloak.proto.ProtoEntities;
import com.lrpe.magiccloak.network.BossBannerPayload;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 系统 B 入侵触发：灵魂进度满后，在主世界生成亡灵潮、开启通往亡灵领域的正式入侵传送门，
 * 在亡灵领域放下首领（每个存档仅一次），并向所有玩家播报。
 *
 * <p>播报节奏：填满瞬间全体玩家屏幕中央打出首领大字（2 秒），大字与摄魂条同时消失后，
 * 才在聊天区公布主世界传送门的坐标；坐标由 {@link InvasionAnnouncer} 延迟执行。
 */
public class InvasionManager {

    /** 一波亡灵的数量。 */
    private static final int WAVE_SIZE = 10;
    /** 亡灵在触发点周围生成的最小/最大半径。 */
    private static final double MIN_RADIUS = 5.0;
    private static final double MAX_RADIUS = 10.0;

    /** 首领大字的显示时长（20 tick = 1 秒）。 */
    public static final int BANNER_TICKS = 40;

    /** 首领大字的语言键，文案在 lang 里。 */
    public static final String BANNER_KEY = "magiccloak.invasion.banner";

    /** 首领在亡灵领域的落点：王座厅台前（结构 local z=52），玩家进厅正面仰视王座。 */
    public static final int BOSS_ARENA_Z = 52;

    public static void trigger(ServerLevel level, BlockPos center) {
        MinecraftServer server = level.getServer();
        SoulInvasionState state = SoulInvasionState.get(server.overworld());

        // 先把王座厅落成，再建门：门的落点 y 取 Heightmap，台基抬起来之前算出来的 y 会把人埋进沙子里
        ServerLevel realm = server.getLevel(RealmDimensions.UNDEAD_REALM);
        if (realm != null) {
            ArenaBuilder.ensureBuilt(realm, state);
        }

        spawnUndeadWave(level, center);
        BlockPos gate = buildMainPortal(level, center);

        if (spawnBossOnce(server, state)) {
            PacketDistributor.sendToAllPlayers(new BossBannerPayload(BANNER_KEY, BANNER_TICKS));
        }
        // 大字与摄魂条消失后再公布门的位置（多留 10 tick 余量，避免文字还没收干净就刷聊天）
        InvasionAnnouncer.schedule(server, BANNER_TICKS + 10,
                () -> InvasionAnnouncer.broadcastGate(server, gate));
    }

    /**
     * 在亡灵领域生成首领；每个存档只会成功一次。
     *
     * @return {@code true} 表示本次真的生成了（用于决定要不要放登场大字）
     */
    public static boolean spawnBossOnce(MinecraftServer server, SoulInvasionState state) {
        if (state.isBossSpawned()) {
            return false;
        }
        ServerLevel realm = server.getLevel(RealmDimensions.UNDEAD_REALM);
        if (realm == null) {
            return false;
        }
        // 先摆王座厅：首领要站在台前，台面没铺好之前不能生成
        ArenaBuilder.ensureBuilt(realm, state);
        double y = RealmPortalEntity.surfaceY(realm, 0, BOSS_ARENA_Z);
        Mob boss = ProtoEntities.NECROMANCER.get().spawn(
                realm,
                BlockPos.containing(0.5, y, BOSS_ARENA_Z + 0.5),
                MobSpawnType.EVENT);
        if (boss == null) {
            return false;
        }
        boss.setPersistenceRequired();
        state.markBossSpawned();
        return true;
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
            // 入侵潮全部由模组亡灵傀儡组成，不再混入原版僵尸
            ProtoEntities.UNDEAD_PUPPET.get().spawn(level, spawnPos, MobSpawnType.EVENT);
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
     *
     * @return 主世界门的方块坐标（用于聊天播报）；领域侧不可用时返回 {@code null}
     */
    public static BlockPos buildMainPortal(ServerLevel overworld, BlockPos center) {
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
            return new BlockPos(gx, (int) gy, gz);
        }

        ServerLevel realm = overworld.getServer().getLevel(RealmDimensions.UNDEAD_REALM);
        if (realm == null) {
            return null;
        }

        // 先确保王座厅与北侧前广场已经整平（已生成则幂等跳过），否则门的高度可能取在沙丘上
        ArenaBuilder.ensureBuilt(realm, SoulInvasionState.get(overworld));

        // 领域侧门放在王座厅以北的前广场，而不是 z=0 的厅门口；落点在门南侧
        int ax = ArenaBuilder.ARRIVAL_GATE_X;
        int az = ArenaBuilder.ARRIVAL_GATE_Z;
        double arrivalLandZ = az + 0.5 + RealmPortalEntity.LANDING_OFFSET;

        // 进入落点 y 取自实际落点列 (ax, az+landShift)
        double realmGateY = RealmPortalEntity.surfaceY(realm, ax, az);
        double realmLandY = RealmPortalEntity.surfaceY(realm, ax, az + landShift);

        // 主世界门：进入亡灵领域，落点 (ax+0.5, realmLandY, arrivalLandZ)
        RealmPortalEntity overworldGate = new RealmPortalEntity(
                ProtoEntities.REALM_PORTAL.get(), overworld,
                gx + 0.5, gy, gz + 0.5);
        overworldGate.configure(
                RealmPortalEntity.GATE_OVERWORLD,
                RealmDimensions.UNDEAD_REALM,
                ax + 0.5, realmLandY, arrivalLandZ);
        overworld.addFreshEntity(overworldGate);

        // 领域门：返回主世界，落点 (gx+0.5, backY, gz+landZ)
        RealmPortalEntity realmGate = new RealmPortalEntity(
                ProtoEntities.REALM_PORTAL.get(), realm,
                ax + 0.5, realmGateY, az + 0.5);
        realmGate.configure(
                RealmPortalEntity.GATE_REALM,
                net.minecraft.world.level.Level.OVERWORLD,
                gx + 0.5, backY, gz + landZ);
        realm.addFreshEntity(realmGate);
        return new BlockPos(gx, (int) gy, gz);
    }
}

