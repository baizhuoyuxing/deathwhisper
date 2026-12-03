package com.lrpe.deathwhisper.invasion;

import com.lrpe.deathwhisper.realm.RealmDimensions;
import com.lrpe.deathwhisper.proto.ProtoEntities;
import com.lrpe.deathwhisper.network.BossBannerPayload;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 系统 B 入侵触发：灵魂进度满后，在主世界生成亡灵潮、开启通往亡灵领域的正式入侵传送门，
 * 在亡灵领域放下首领（每个存档仅一次），并向所有玩家播报。
 *
 * <p>播报节奏：填满瞬间全体玩家屏幕中央打出首领大字（2 秒），大字与摄魂条同时消失后，
 * 才在聊天区公布主世界传送门的坐标；坐标由 {@link InvasionAnnouncer} 延迟执行。
 */
public class InvasionManager {

    private static final Logger LOGGER = LoggerFactory.getLogger("deathwhisper/Invasion");

    /** 入侵潮配置：5 傀儡 + 2 黑铠 + 3 翼龙 + 3 射手。 */
    private static final int WAVE_PUPPETS = 5;
    private static final int WAVE_BLACKGUARDS = 2;
    private static final int WAVE_PTEROSAURS = 3;
    private static final int WAVE_ARCHERS = 3;
    /** 亡灵在触发点周围生成的最小/最大半径。 */
    private static final double MIN_RADIUS = 5.0;
    private static final double MAX_RADIUS = 10.0;
    /** 单只怪找落点的最大尝试次数。 */
    private static final int SPAWN_ATTEMPTS = 10;

    /** 首领大字的显示时长（20 tick = 1 秒）。 */
    public static final int BANNER_TICKS = 40;

    /** 首领大字的语言键，文案在 lang 里。 */
    public static final String BANNER_KEY = "deathwhisper.invasion.banner";

    /** 首领在亡灵领域的落点：王座厅台前（结构 local z=52），玩家进厅正面仰视王座。 */
    public static final int BOSS_ARENA_Z = ArenaBuilder.HALL_Z;

    public static void trigger(ServerLevel level, BlockPos center) {
        MinecraftServer server = level.getServer();
        SoulInvasionState state = SoulInvasionState.get(server.overworld());

        // 先把王座厅落成，再建门：门的落点 y 取 Heightmap，台基抬起来之前算出来的 y 会把人埋进沙子里
        ServerLevel realm = server.getLevel(RealmDimensions.UNDEAD_REALM);
        if (realm != null) {
            ArenaBuilder.ensureBuilt(realm, state);
        }

        spawnInvasionWave(level, center.getCenter());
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
        double y = ArenaBuilder.hallFloorY(realm);
        Mob boss = ProtoEntities.NECROMANCER.get().spawn(
                realm,
                BlockPos.containing(ArenaBuilder.HALL_X + 0.5, y, BOSS_ARENA_Z + 0.5),
                MobSpawnType.EVENT);
        if (boss == null) {
            return false;
        }
        boss.setPersistenceRequired();
        state.markBossSpawned();
        return true;
    }

    /**
     * 在 center 周围放出一整波入侵亡灵（5 傀儡 + 2 黑铠 + 3 翼龙 + 3 射手）。
     *
     * <p>全部用 {@code EntityType.create} + {@code addFreshEntity} 直接落地，不经
     * {@code FinalizeSpawn}，避免刷怪规则/地形判定让整波静默失败；落地位置由高度图决定并
     * 校验碰撞盒，翼龙抬高 6 格；全部设为持久，玩家走远也不会消失。
     *
     * @return 实际生成数量
     */
    public static int spawnInvasionWave(ServerLevel level, Vec3 center) {
        int puppets = spawnGround(level, center, ProtoEntities.UNDEAD_PUPPET.get(), WAVE_PUPPETS, 0);
        int blackguards = spawnGround(level, center, ProtoEntities.BLACKGUARD_TITAN.get(), WAVE_BLACKGUARDS, 0);
        int archers = spawnGround(level, center, ProtoEntities.WRAITH_ARCHER.get(), WAVE_ARCHERS, 0);
        int pterosaurs = spawnGround(level, center, ProtoEntities.SKELETAL_PTEROSAUR.get(), WAVE_PTEROSAURS, 6);
        LOGGER.info("[Invasion] 入侵潮：puppet={} blackguard={} archer={} pterosaur={}",
                puppets, blackguards, archers, pterosaurs);
        return puppets + blackguards + archers + pterosaurs;
    }

    /**
     * 在环形区域里为 count 个实体找落点并生成。
     *
     * @param lift 相对地面的抬升（翼龙这类空中单位传 6，地面单位传 0）
     */
    private static <T extends Mob> int spawnGround(ServerLevel level, Vec3 center,
                                                   EntityType<T> type, int count, int lift) {
        int spawned = 0;
        for (int i = 0; i < count; i++) {
            for (int attempt = 0; attempt < SPAWN_ATTEMPTS; attempt++) {
                double angle = level.random.nextDouble() * Math.PI * 2.0;
                double radius = MIN_RADIUS + level.random.nextDouble() * (MAX_RADIUS - MIN_RADIUS);
                int x = Mth.floor(center.x + Math.cos(angle) * radius);
                int z = Mth.floor(center.z + Math.sin(angle) * radius);
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + lift;
                Vec3 pos = new Vec3(x + 0.5D, y, z + 0.5D);
                if (!level.noCollision(type.getSpawnAABB(pos.x, pos.y, pos.z))) {
                    continue;
                }
                T mob = type.create(level);
                if (mob == null) {
                    continue;
                }
                mob.moveTo(pos.x, pos.y, pos.z, level.random.nextFloat() * 360.0F, 0.0F);
                mob.setPersistenceRequired();
                if (level.addFreshEntity(mob)) {
                    spawned++;
                }
                break;
            }
        }
        return spawned;
    }

    /** 领域可搜范围：以城堡中心为基准的半边长（块）。30×30 区块 = 480 格，留一格区块余量。 */
    private static final int REALM_SEARCH_HALF = 208;

    /** 一次选点最多生成多少个区块（每块约 200 ms，必须设上限，否则入侵触发瞬间会卡十几秒）。 */
    private static final int ARRIVAL_CHUNK_TRIES = 8;

    /** 每个候选区块内部试几列。 */
    private static final int ARRIVAL_COLUMNS_PER_CHUNK = 8;

    /** 攒够这么多可用候选就随机挑一个，避免总是取「第一个命中」。 */
    private static final int ARRIVAL_CANDIDATES = 4;

    /**
     * 在亡灵领域「可活动范围」里随机挑一处作为到达门位置。
     *
     * <p>可活动范围 = 世界边界以内、玩家站得住也走得出去的开阔地面：
     * 脚下实心、头顶 3 格空气、能看到天空（排除洞穴和建筑内部），并且不在城堡 footprint 内。
     *
     * <p>随机方式：先在整片荒原的方形范围里均匀撒点（不是只在一个窄环带上），
     * 命中若干候选后再从候选里随机挑一个，所以不会出现「总是落在同一侧」；
     * 只有整片范围都找不到可用地面时才退回北广场。
     */
    public static BlockPos pickArrivalSpot(ServerLevel realm) {
        int keepOutX0 = ArenaBuilder.ORIGIN_X - 8;
        int keepOutX1 = ArenaBuilder.ORIGIN_X + CastleBuilder.SIZE_X + 8;
        int keepOutZ0 = ArenaBuilder.ORIGIN_Z - 8;
        int keepOutZ1 = ArenaBuilder.ORIGIN_Z + CastleBuilder.SIZE_Z + 8;
        int landShift = (int) Math.floor(0.5 + RealmPortalEntity.LANDING_OFFSET);
        int centerX = ArenaBuilder.ORIGIN_X + CastleBuilder.SIZE_X / 2;
        int centerZ = ArenaBuilder.ORIGIN_Z + CastleBuilder.SIZE_Z / 2;

        long startedAt = System.nanoTime();
        List<BlockPos> candidates = new java.util.ArrayList<>();
        java.util.Set<Long> visitedChunks = new java.util.HashSet<>();

        // 外层随机挑区块（每块只生成一次，总量受限），内层在区块里随机挑列，
        // 既保证散布够开，又不会因为生成几十个区块把服务器线程卡住十几秒。
        for (int chunkTry = 0; chunkTry < ARRIVAL_CHUNK_TRIES && candidates.size() < ARRIVAL_CANDIDATES; chunkTry++) {
            int baseX = centerX + realm.random.nextInt(REALM_SEARCH_HALF * 2 + 1) - REALM_SEARCH_HALF;
            int baseZ = centerZ + realm.random.nextInt(REALM_SEARCH_HALF * 2 + 1) - REALM_SEARCH_HALF;
            if (baseX > keepOutX0 && baseX < keepOutX1 && baseZ > keepOutZ0 && baseZ < keepOutZ1) {
                continue;
            }
            long key = ((long) (baseX >> 4) << 32) ^ ((baseZ >> 4) & 0xFFFFFFFFL);
            if (!visitedChunks.add(key)) {
                continue;
            }
            realm.getChunk(baseX >> 4, baseZ >> 4);
            for (int col = 0; col < ARRIVAL_COLUMNS_PER_CHUNK; col++) {
                int x = (baseX & ~15) + realm.random.nextInt(16);
                int z = (baseZ & ~15) + realm.random.nextInt(16);
                if (x > keepOutX0 && x < keepOutX1 && z > keepOutZ0 && z < keepOutZ1) {
                    continue;
                }
                if (!isWalkableGround(realm, x, z) || !isWalkableGround(realm, x, z + landShift)) {
                    continue;
                }
                candidates.add(new BlockPos(x, surface(realm, x, z), z));
                if (candidates.size() >= ARRIVAL_CANDIDATES) {
                    break;
                }
            }
        }

        if (!candidates.isEmpty()) {
            BlockPos spot = candidates.get(realm.random.nextInt(candidates.size()));
            LOGGER.info("[Invasion] 领域到达门随机落在 ({}, {})，候选 {} 个，选点耗时 {} ms",
                    spot.getX(), spot.getZ(), candidates.size(),
                    (System.nanoTime() - startedAt) / 1_000_000L);
            return spot;
        }

        LOGGER.info("[Invasion] 随机落点未命中，退回北广场 ({}, {})，选点耗时 {} ms",
                ArenaBuilder.ARRIVAL_GATE_X, ArenaBuilder.ARRIVAL_GATE_Z,
                (System.nanoTime() - startedAt) / 1_000_000L);
        return new BlockPos(ArenaBuilder.ARRIVAL_GATE_X,
                surface(realm, ArenaBuilder.ARRIVAL_GATE_X, ArenaBuilder.ARRIVAL_GATE_Z),
                ArenaBuilder.ARRIVAL_GATE_Z);
    }

    /**
     * 主世界门的位置：在玩家周围 2~6 格随机取角度与距离，要求落点与落客列都能站人。
     *
     * <p>之前写死「玩家东侧 2 格」，每次入侵门都出现在同一个方位，看着不像随机事件；
     * 这里随机一圈找地面，找不到再退回东侧 2 格。
     */
    private static BlockPos pickOverworldGateSpot(ServerLevel overworld, BlockPos center) {
        int landShift = (int) Math.floor(0.5 + RealmPortalEntity.LANDING_OFFSET);
        for (int attempt = 0; attempt < 16; attempt++) {
            double angle = overworld.random.nextDouble() * Math.PI * 2.0D;
            double dist = 2.0D + overworld.random.nextDouble() * 4.0D;
            int x = center.getX() + (int) Math.round(Math.cos(angle) * dist);
            int z = center.getZ() + (int) Math.round(Math.sin(angle) * dist);
            if (!isWalkableGround(overworld, x, z) || !isWalkableGround(overworld, x, z + landShift)) {
                continue;
            }
            LOGGER.info("[Invasion] 主世界门随机落在 ({}, {})（角度 {}°，距离 {}）",
                    x, z, Math.round(Math.toDegrees(angle)), Math.round(dist * 10) / 10.0D);
            return new BlockPos(x, surface(overworld, x, z), z);
        }
        LOGGER.info("[Invasion] 主世界门随机未命中，退回玩家东侧 2 格");
        return center.offset(2, 0, 0);
    }

    private static int surface(ServerLevel realm, int x, int z) {
        return realm.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
    }

    /** 该列是不是可站立、且走得出去的开阔地面：实心地面 + 上方 3 格空气 + 见得到天。 */
    private static boolean isWalkableGround(ServerLevel realm, int x, int z) {
        int y = surface(realm, x, z);
        if (y <= realm.getMinBuildHeight() + 8) {
            return false;
        }
        BlockPos ground = new BlockPos(x, y - 1, z);
        if (!realm.getBlockState(ground).isSolidRender(realm, ground)) {
            return false;
        }
        for (int dy = 0; dy < 3; dy++) {
            if (!realm.getBlockState(ground.above(dy + 1)).isAir()) {
                return false;
            }
        }
        // 头顶必须是露天的：这一列的地表高度就是这个站立面，说明上面没有屋顶、洞穴顶或树冠。
        // 不能用 canSeeSky —— 亡灵领域的 dimension_type 里 has_skylight=false，那会恒为 false。
        return realm.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) == y;
    }

    /**
     * 开发用：清掉主世界与亡灵领域里所有现存的传送门实体，返回清掉的数量。
     * 用于重测「随机到达点」——门不删掉的话 {@link #buildMainPortal} 会直接复用旧的。
     */
    public static int purgePortals(MinecraftServer server) {
        int removed = 0;
        for (ServerLevel level : server.getAllLevels()) {
            List<RealmPortalEntity> gates = level.getEntitiesOfClass(RealmPortalEntity.class,
                    new AABB(-30000000, -64, -30000000, 30000000, 320, 30000000));
            for (RealmPortalEntity gate : gates) {
                gate.discard();
                removed++;
            }
        }
        return removed;
    }

    /**
     * 建立正式入侵传送门：主世界门（进入亡灵领域）+ 亡灵领域配对返回门。
     * 所有落点均用 Heightmap 取真实地表，并与门体错开 LANDING_OFFSET，避免落地即回弹。
     *
     * <p>public 以便开发者命令（/deathwhisper portal）在不依赖自然取魂的情况下直接建立配对门。
     *
     * @return 主世界门的方块坐标（用于聊天播报）；领域侧不可用时返回 {@code null}
     */
    public static BlockPos buildMainPortal(ServerLevel overworld, BlockPos center) {
        // 主世界门位置：在玩家周围 2~6 格随机挑一处能站人的地面，不再固定「东侧 2 格」
        BlockPos gateSpot = pickOverworldGateSpot(overworld, center);
        int gx = gateSpot.getX();
        int gz = gateSpot.getZ();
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

        // 领域侧门的位置：每次入侵都重新随机选点，并清掉上一轮留下的领域门，
        // 否则一个存档里所有入侵都会落在同一个「首次随机」的位置。
        SoulInvasionState state = SoulInvasionState.get(overworld);
        for (RealmPortalEntity oldGate : realm.getEntitiesOfClass(RealmPortalEntity.class,
                new AABB(-30000000, -64, -30000000, 30000000, 320, 30000000))) {
            oldGate.discard();
        }
        BlockPos spot = pickArrivalSpot(realm);
        state.setArrivalPoint(spot.getX(), spot.getZ());
        int ax = state.getArrivalX();
        int az = state.getArrivalZ();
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


