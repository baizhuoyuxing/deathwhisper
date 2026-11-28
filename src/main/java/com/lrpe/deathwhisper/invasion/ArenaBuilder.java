package com.lrpe.deathwhisper.invasion;

import com.lrpe.deathwhisper.realm.RealmBlocks;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import org.slf4j.Logger;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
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

    /** 结构文件 id（对应 data/deathwhisper/structure/undead_stronghold/throne_hall.nbt）。 */
    public static final ResourceLocation HALL_ID =
            ResourceLocation.fromNamespaceAndPath("deathwhisper", "undead_stronghold/throne_hall");

    /**
     * 王座厅结构西北角的世界坐标：结构 x −30…30、z 0…64，王座在 z≈52。
     * 入口立面位于 z=0 一侧；玩家落点与返回门放在厅北的前广场上，不直接贴在门口。
     */
    public static final int ORIGIN_X = -30;
    public static final int ORIGIN_Z = 0;

    /** 进场前广场向北整平到的 z：在结构 footprint（z≥0）之外额外铺出的一段空地。 */
    public static final int FORECOURT_Z = -32;

    /** 领域侧返回门的固定方块 x/z；玩家从主世界进入后落在门南侧 LANDING_OFFSET 处，再步行到 z=0 的厅门。 */
    public static final int ARRIVAL_GATE_X = 0;
    public static final int ARRIVAL_GATE_Z = -28;

    /** 收束门基点：台前 2 格，保证 48 格吸取半径罩得住整个厅。 */
    public static final int COLLAPSE_Z = 44;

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
        if (state.isArenaBuilt()) {
            LOGGER.info("[Arena] 跳过建造：存档标记 arenaBuilt=true");
            return false;
        }
        StructureTemplate template = realm.getStructureManager().get(HALL_ID).orElse(null);
        if (template == null) {
            LOGGER.warn("[Arena] 结构模板缺失：{}", HALL_ID);
            return false;
        }
        Vec3i size = template.getSize();
        LOGGER.info("[Arena] 模板尺寸 {}", size);

        // 整平区在结构 z=0…64 之外向北延伸到 FORECOURT_Z，铺出进场前广场；
        // 结构本身仍从 ORIGIN_Z=0 放置，Boss 落点、收束门等内部对齐坐标保持不变。
        int flatZ0 = FORECOURT_Z;
        int flatSizeZ = (ORIGIN_Z + size.getZ()) - FORECOURT_Z;
        int baseY = flatten(realm, ORIGIN_X, flatZ0, size.getX(), flatSizeZ);

        BlockPos origin = new BlockPos(ORIGIN_X, baseY, ORIGIN_Z);
        LOGGER.info("[Arena] 台基 y={}，结构原点 {}", baseY, origin);
        StructurePlaceSettings settings = new StructurePlaceSettings()
                .setIgnoreEntities(false)
                .setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING);
        boolean placed = template.placeInWorld(realm, origin, origin, settings, realm.random, 2);
        LOGGER.info("[Arena] placeInWorld 返回值 {}", placed);
        if (placed) {
            sampleLog(realm, origin, size);
            state.markArenaBuilt();
            // 结构原样落盘后立刻把过粗过密的骨柱改细改疏（版本标记写入存档）。
            HallPillarTrim.trimAfterBuild(realm);
            // 随后做黑金红装修（金道红毯/包金/暖光/入口加宽）。
            HallRenovation.applyAfterBuild(realm, baseY);
        }
        return placed;
    }

    /** 放置后抽查几个关键格，确认方块真的写进了世界（诊断"以为建好了实际是空的"）。 */
    private static void sampleLog(ServerLevel level, BlockPos origin, Vec3i size) {
        int midX = size.getX() / 2;
        int[][] samples = {
                {midX, 0, 54},
                {midX, 3, 54},
                {0, 0, 0},
                {size.getX() - 1, 0, size.getZ() - 1}
        };
        for (int[] s : samples) {
            BlockPos pos = origin.offset(s[0], s[1], s[2]);
            LOGGER.info("[Arena] 抽样 {} -> {}", pos, level.getBlockState(pos));
        }
    }

    /**
     * 把整片场地抬到区域内最高地表，返回台基的 y。
     *
     * <p>只填空、不削山——削山会破坏地形噪声的一致性，抬到最高点最省事，
     * 边缘自然形成一圈台地。
     */
    private static int flatten(ServerLevel level, int x0, int z0, int sx, int sz) {
        // 关键：先把整片场地覆盖到的区块全部生成。
        // 未生成区块的 Heightmap 是空表，getHeight 会返回 minBuildHeight(-64)，
        // 取 max 后峰值算成 0，整个王座厅就被埋到世界底部去了（外面只看得到荒原）。
        int cx0 = x0 >> 4;
        int cx1 = (x0 + sx - 1) >> 4;
        int cz0 = z0 >> 4;
        int cz1 = (z0 + sz - 1) >> 4;
        for (int cx = cx0; cx <= cx1; cx++) {
            for (int cz = cz0; cz <= cz1; cz++) {
                level.getChunk(cx, cz);
            }
        }

        int floor = level.getMinBuildHeight();
        int peak = floor;
        for (int x = 0; x < sx; x++) {
            for (int z = 0; z < sz; z++) {
                peak = Math.max(peak, level.getHeight(Heightmap.Types.WORLD_SURFACE, x0 + x, z0 + z));
            }
        }

        LOGGER.info("[Arena] 四角地表高度 {} / {} / {} / {}（minBuild={}，峰值={}）",
                level.getHeight(Heightmap.Types.WORLD_SURFACE, x0, z0),
                level.getHeight(Heightmap.Types.WORLD_SURFACE, x0 + sx - 1, z0),
                level.getHeight(Heightmap.Types.WORLD_SURFACE, x0, z0 + sz - 1),
                level.getHeight(Heightmap.Types.WORLD_SURFACE, x0 + sx - 1, z0 + sz - 1),
                floor, peak);

        // 双保险：地形要是真的全平到基岩层以下，就退回海平面，绝不把厅埋进地底
        if (peak <= floor + 8) {
            int sea = level.getSeaLevel();
            LOGGER.warn("[Arena] 峰值异常（{}），回退到海平面 {}", peak, sea);
            peak = sea;
        }
        BlockState fill = RealmBlocks.SORROW_SAND.get().defaultBlockState();
        for (int x = 0; x < sx; x++) {
            for (int z = 0; z < sz; z++) {
                int h = level.getHeight(Heightmap.Types.WORLD_SURFACE, x0 + x, z0 + z);
                for (int y = h; y < peak; y++) {
                    level.setBlock(new BlockPos(x0 + x, y, z0 + z), fill, 2);
                }
            }
        }
        return peak;
    }
}
