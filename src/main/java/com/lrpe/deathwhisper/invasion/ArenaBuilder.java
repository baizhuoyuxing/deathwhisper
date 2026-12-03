package com.lrpe.deathwhisper.invasion;

import com.lrpe.deathwhisper.realm.RealmBlocks;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import org.slf4j.Logger;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * 王座厅：把 {@code data/deathwhisper/structure/undead_stronghold/throne_hall.nbt}
 * 一次性摆在亡灵领域的固定坐标上。
 *
 * <p>为什么不走 worldgen：首领落点、入口门、收束门三者必须逐格对齐，随机放置拿不到这个精度。
 * 这里先按 Heightmap 把 61×65 的场地整平到最高地表，再把结构整体压上去，
 * 保证柱子不会半埋、台面不会悬空。
 */
public final class ArenaBuilder {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** 旧王座厅结构 id；城堡模式已不再使用，留作回滚锚点。 */
    public static final ResourceLocation HALL_ID =
            ResourceLocation.fromNamespaceAndPath("deathwhisper", "undead_stronghold/throne_hall");

    /**
     * 整座城堡（九块拼合）的西北角世界坐标。
     *
     * <p>城堡局部 112×48×112，内部大厅质心在局部 (46,61)。这里让大厅质心正好落在
     * 世界 (0,32)，于是旧玩法里以 x=0、z≈32~52 为中轴的 Boss 落点、魂匣、收束门
     * 仍然落在新大厅肚子里，不必整体重标。
     */
    public static final int ORIGIN_X = -46;
    public static final int ORIGIN_Z = -29;

    /** 进场前广场向北整平到的 z（城堡北墙在 z=−29，广场再往北留一段）。 */
    public static final int FORECOURT_Z = -46;

    /** 领域侧返回门：正对北墙那道被砸穿的豁口，玩家落点在其南侧。 */
    public static final int ARRIVAL_GATE_X = -10;
    public static final int ARRIVAL_GATE_Z = -40;

    /** 整平/清场在城堡 footprint 之外额外留的余量。 */
    private static final int MARGIN = 8;

    /**
     * 大厅地板相对台基的高度：实机探针在 (−7,−7) 量到紫色地毯块在 y=74、站立面 y=75，
     * 即 baseY + 5。城堡有屋顶，不能用 heightmap 取 Boss 落点（会取到屋顶），
     * 所以 Boss / 魂匣 / 收束门一律走 {@link #hallFloorY}。
     */
    public static final int HALL_FLOOR_LOCAL_Y = 5;

    /** 大厅中心的世界坐标（线下扫 3D 占用网格找出的最大室内空腔：local x 39 / z 22）。 */
    public static final int HALL_X = ORIGIN_X + 39;
    public static final int HALL_Z = ORIGIN_Z + 22;

    /** 城堡最终所在的世界范围边长。 */
    public static final int FOOT_SX = CastleBuilder.SIZE_X;
    public static final int FOOT_SZ = CastleBuilder.SIZE_Z;

    /** 收束门基点：台前 2 格，保证 48 格吸取半径罩得住整个厅。 */
    public static final int COLLAPSE_Z = 44;

    /**
     * 王座厅台基允许的最低高度。
     * 低于它说明地表根本没取到（未生成区块的 heightmap 会返回 -64），
     * 那样整座厅会被一砖一砖砌进虚空底部 —— 实机见过厅角方块落在 y=-64。
     */
    private static final int MIN_HALL_BASE_Y = 40;

    private ArenaBuilder() {
    }

    /** 开发用：无条件重建一次王座厅（老存档里已经生成过首领时靠它补建）。 */
    public static boolean rebuild(ServerLevel realm, SoulInvasionState state) {
        state.debugResetArena();
        return ensureBuilt(realm, state);
    }

    /**
     * 确保王座厅已生成；同一个存档只做一次。
     *
     * @return {@code true} 表示本次真的建好了
     */
    public static boolean ensureBuilt(ServerLevel realm, SoulInvasionState state) {
        // 快速路径：建过且记下了台基高度 —— 只抽查大厅质心那 3 格方块，不加载整平区。
        // 之前无论建没建都先把整平区 81 个区块全 loadChunks 一遍，这活儿在入侵那一瞬间要跑两次，
        // 是「摄魂条满的瞬间整个游戏卡住」的主要来源。
        if (state.isArenaBuilt() && state.getArenaBaseY() > MIN_HALL_BASE_Y) {
            if (castleStandsAt(realm, state.getArenaBaseY())) {
                return false;
            }
            LOGGER.warn("[Arena] 存档标记为已建，但城堡底不在 y={}（多半建到虚空去了），强制重建",
                    state.getArenaBaseY());
            state.debugResetArena();
        }

        // 整平区 = 城堡 footprint + 四周余量，向北延伸到前广场（返回门所在的那条空地）。
        int flatX0 = ORIGIN_X - MARGIN;
        int flatZ0 = FORECOURT_Z;
        int flatSX = CastleBuilder.SIZE_X + MARGIN * 2;
        int flatSZ = (ORIGIN_Z + CastleBuilder.SIZE_Z + MARGIN) - FORECOURT_Z;

        // 第一道修复：先把整平区覆盖到的区块全部加载/生成，再取地表高度。
        // 顺序反了就是上一次实机的事故：未生成区块的 heightmap 是空表、返回 -64，
        // 于是台基算成 -64，整座城堡被砌在虚空底部。
        loadChunks(realm, flatX0, flatZ0, flatSX, flatSZ);
        int baseY = sampleBaseY(realm, flatZ0);
        if (baseY <= MIN_HALL_BASE_Y) {
            LOGGER.warn("[Arena] 地表采样异常 baseY={}，回退到 {}", baseY, MIN_HALL_BASE_Y);
            baseY = MIN_HALL_BASE_Y;
        }

        if (state.isArenaBuilt()) {
            // 老存档没有 arena_base_y 记录，只能按当前台基校验一次；校验完就补上记录。
            if (castleStandsAt(realm, baseY)) {
                LOGGER.info("[Arena] 跳过建造：存档标记 arenaBuilt=true，城堡底 y={} 在位", baseY);
                state.setArenaBaseY(baseY);
                return false;
            }
            LOGGER.warn("[Arena] 存档标记为已建，但城堡底不在 y={}（多半建到虚空去了），强制重建", baseY);
            state.debugResetArena();
        }
        LOGGER.info("[Arena] 城堡 {}×{}×{}，台基 y={}",
                CastleBuilder.SIZE_X, CastleBuilder.SIZE_Y, CastleBuilder.SIZE_Z, baseY);

        // 重建前清场：旧厅连同台基一起清空，再统一整平。
        // 旧实现直接按 heightmap 峰值整平，而区域里已经站着旧厅，heightmap 把旧结构顶算成地表，
        // 峰值被抬高，新结构就建在更高的台基上、旧厅还留在原处 —— 视觉上整座建筑“浮空”。
        clearAbove(realm, flatX0, flatZ0, flatSX, flatSZ,
                baseY - 10, baseY + CastleBuilder.SIZE_Y + 6);
        // 第二道修复：把残留在虚空底部的旧厅（误建产物）一并抹掉。
        clearAbove(realm, flatX0, flatZ0, flatSX, flatSZ,
                realm.getMinBuildHeight(), MIN_HALL_BASE_Y - 10);
        flattenTo(realm, flatX0, flatZ0, flatSX, flatSZ, baseY);

        BlockPos origin = new BlockPos(ORIGIN_X, baseY - 1, ORIGIN_Z);
        LOGGER.info("[Arena] 城堡原点 {}", origin);

        int pieces = CastleBuilder.placePieces(realm, origin);
        if (pieces < 9) {
            LOGGER.error("[Arena] 城堡只铺上 {}/9 块，判定失败", pieces);
            return false;
        }
        // 做旧：风化 + 塌方 + 豁口 + 藤蔓蛛网碎石（固定种子，重建形状一致）。
        CastleBuilder.ruin(realm, origin, 0x5EEDCA57L);
        sampleLog(realm, origin);
        state.markArenaBuilt();
        state.setArenaBaseY(baseY);

        // 旧的按坐标写死的装修（骨柱改细/黑金红装修）是为 61×65 的老厅写的，
        // 换城堡后坐标全不对，会往城堡肚子上乱刷方块，这里整段停用。
        return true;
    }

    /** 放置后抽查几个关键格，确认方块真的写进了世界（诊断"以为建好了实际是空的"）。 */
    private static void sampleLog(ServerLevel level, BlockPos origin) {
        int[][] samples = {
                { CastleBuilder.HALL_LOCAL_X, 0, CastleBuilder.HALL_LOCAL_Z },  // 大厅正下方地面
                { CastleBuilder.HALL_LOCAL_X, 6, CastleBuilder.HALL_LOCAL_Z },  // 大厅肚子里
                { 0, 0, 0 },                                                    // 西北角
                { CastleBuilder.SIZE_X - 1, 0, CastleBuilder.SIZE_Z - 1 }        // 东南角
        };
        for (int[] s : samples) {
            BlockPos pos = origin.offset(s[0], s[1], s[2]);
            LOGGER.info("[Arena] 抽样 {} -> {}", pos, level.getBlockState(pos));
        }
    }

    /**
     * 重建前清场：把 [fromY, toY] 区间内的所有方块置空（地面基准以下不动）。
     *
     * <p>这一步是“浮空厅”的根治手段：旧存档里已经站着一整套王座厅，重建时如果不清掉，
     * 新结构会叠在旧结构上方，视觉上就是整座厅飘在空中。
     */
    private static void clearAbove(ServerLevel level, int x0, int z0, int sx, int sz, int fromY, int toY) {
        int cleared = 0;
        for (int x = 0; x < sx; x++) {
            for (int z = 0; z < sz; z++) {
                for (int y = fromY; y <= toY; y++) {
                    BlockPos p = new BlockPos(x0 + x, y, z0 + z);
                    if (!level.getBlockState(p).isAir()) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                        cleared++;
                    }
                }
            }
        }
        LOGGER.info("[Arena] cleared old structure blocks={} (y {}~{})", cleared, fromY, toY);
    }

    /** 强制加载整平区覆盖的所有区块（未生成的现场生成），heightmap 才拿得到真实地表。 */
    private static void loadChunks(ServerLevel level, int x0, int z0, int sx, int sz) {
        int cx0 = x0 >> 4;
        int cx1 = (x0 + sx - 1) >> 4;
        int cz0 = z0 >> 4;
        int cz1 = (z0 + sz - 1) >> 4;
        for (int cx = cx0; cx <= cx1; cx++) {
            for (int cz = cz0; cz <= cz1; cz++) {
                level.getChunk(cx, cz);
            }
        }
    }

    /**
     * 台基高度只从「城堡 footprint 之外」的进场前广场取。
     *
     * <p>踩过的坑：WORLD_SURFACE 会把已经站着的结构算进地表。以前用结构范围内采样，
     * 旧厅的屋顶就成了“地表”，每重建一次台基抬高约 32 格 —— 抬到最后整座建筑悬空。
     * 现在只采广场，台基永远与广场齐平。
     */
    private static int sampleBaseY(ServerLevel level, int flatZ0) {
        int[] xs = { ORIGIN_X - MARGIN + 4, 0, ORIGIN_X + CastleBuilder.SIZE_X + MARGIN - 4 };
        int[] zs = { flatZ0 + 2, flatZ0 + 7, flatZ0 + 12 };
        int best = Integer.MIN_VALUE;
        for (int x : xs) {
            for (int z : zs) {
                best = Math.max(best, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z));
            }
        }
        return best;
    }

    /** 城堡是否真的站在这个台基上：大厅质心下方一格是实心就算在位。 */
    private static boolean castleStandsAt(ServerLevel level, int baseY) {
        int cx = HALL_X;
        int cz = ORIGIN_Z + CastleBuilder.HALL_LOCAL_Z;
        int[] ys = { baseY, baseY + 1, baseY + 2 };
        for (int y : ys) {
            if (!level.getBlockState(new BlockPos(cx, y, cz)).isAir()) {
                return true;
            }
        }
        return false;
    }

    /**
     * 大厅地板的世界 Y：Boss 落点、魂匣台、收束门都按它算。
     *
     * <p>城堡整体比台基低一格（origin.y = baseY - 1），所以大厅站立面是 baseY + 4。
     * 不用 heightmap：城堡有屋顶，采样会取到屋顶高度，首领就会站在房顶上。
     */
    public static double hallFloorY(ServerLevel realm) {
        int baseY = sampleBaseY(realm, FORECOURT_Z);
        if (baseY <= MIN_HALL_BASE_Y) {
            baseY = MIN_HALL_BASE_Y;
        }
        return baseY - 1 + HALL_FLOOR_LOCAL_Y;
    }

    /**
     * 统一整平到固定基准 y：低于基准填悲怨沙，高于基准削平。
     *
     * <p>基准取进场前广场的地表，保证王座厅永远和前广场齐平，重建多少次都不会往上叠。
     * 注意未生成区块的 heightmap 是空表（返回 -64），所以先把覆盖到的区块全部加载。
     */
    private static void flattenTo(ServerLevel level, int x0, int z0, int sx, int sz, int baseY) {
        int cx0 = x0 >> 4;
        int cx1 = (x0 + sx - 1) >> 4;
        int cz0 = z0 >> 4;
        int cz1 = (z0 + sz - 1) >> 4;
        for (int cx = cx0; cx <= cx1; cx++) {
            for (int cz = cz0; cz <= cz1; cz++) {
                level.getChunk(cx, cz);
            }
        }

        BlockState fill = RealmBlocks.SORROW_SAND.get().defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();
        int filled = 0;
        int cut = 0;
        for (int x = 0; x < sx; x++) {
            for (int z = 0; z < sz; z++) {
                BlockPos columnBase = new BlockPos(x0 + x, baseY, z0 + z);
                int h = level.getHeight(Heightmap.Types.WORLD_SURFACE, x0 + x, z0 + z);
                for (int y = h; y < baseY; y++) {
                    level.setBlock(columnBase.atY(y), fill, 2);
                    filled++;
                }
                for (int y = baseY; y < h; y++) {
                    level.setBlock(columnBase.atY(y), air, 2);
                    cut++;
                }
            }
        }
        LOGGER.info("[Arena] flattened to baseY={} (filled={}, cut={})", baseY, filled, cut);
    }
}

