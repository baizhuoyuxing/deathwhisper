package com.lrpe.deathwhisper.invasion;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.realm.RealmBlocks;
import com.lrpe.deathwhisper.realm.RealmDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;

/**
 * 王座厅「金碧辉煌」翻新：在不改变大厅主体结构与战斗空间的前提下，把黑石沙厅
 * 升级成黑金红配色的亡灵帝王厅。所有改动都是<b>同层材质替换或贴地薄毯</b>，
 * 不在 Boss 战中央新增有碰撞的方块，也不碰魂匣、祭台、传送门。
 *
 * <ul>
 *   <li>入口：拆掉门洞两侧厚重门垛与门前骨矮墩，门洞加宽到 13 格；新断面包金，
 *       加金门框与门楣、金门槛；</li>
 *   <li>地面：中轴 7 格金道（替换沙层）+ 5 格红地毯，两侧嵌荧石暖灯；</li>
 *   <li>墙面：黑石墙脚/墙顶加镶金黑石腰线，固定间隔金徽章；</li>
 *   <li>柱：保留细柱的柱础角、束环、柱头包金；</li>
 *   <li>王座：三级台阶踏面、台基雕纹围栏整圈、王座边缘包金。</li>
 * </ul>
 *
 * <p>版本写入 {@link SoulInvasionState#getHallRenoVersion()}，老存档走进厅门时补执行；
 * 调整规则后递增 {@link #VERSION}。所有替换都校验原方块，重复执行/已有玩家改动时安全。
 */
@EventBusSubscriber(modid = Deathwhisper.MODID)
public final class HallRenovation {

    private static final Logger LOGGER = LoggerFactory.getLogger("deathwhisper/HallReno");

    public static final int VERSION = 2;

    /** 玩家 z 到达此值（接近厅门）后执行。 */
    private static final int TRIGGER_Z = -8;

    // —— 结构坐标常量（x 0..60，z 0..64，地面 y0）——
    private static final int CX = 30;          // 中轴结构 x
    private static final int Z_START = 6;      // 红毯起点（门墙 z4-5 之内）
    private static final int Z_END = 42;       // 红毯终点（第一级台阶 z43 之前）

    /** 保留并包金的柱索引（与 {@link HallPillarTrim} 的 KEEP 一致）。 */
    private static final Set<Integer> KEEP = Set.of(0, 2, 4, 6);
    private static final int[][] LEFT_PILLARS = {
            {24, 13}, {19, 15}, {14, 18}, {11, 23}, {9, 28},
            {8, 34}, {9, 40}, {11, 45}, {14, 50}, {19, 53}, {24, 55}
    };

    private HallRenovation() {
    }

    /** 已确认装修完的维度（同 {@link HallPillarTrim} 的短路机制）。 */
    private static ServerLevel settledLevel = null;

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!(player.level() instanceof ServerLevel level)) {
            return;
        }
        if (level == settledLevel) {
            return;
        }
        if (!level.dimension().equals(RealmDimensions.UNDEAD_REALM)
                || player.getZ() < TRIGGER_Z) {
            return;
        }
        SoulInvasionState state = SoulInvasionState.get(level);
        if (!state.isArenaBuilt() || state.getHallRenoVersion() >= VERSION) {
            settledLevel = level;
            return;
        }
        // 装修前先确保粗柱已削细（老存档可能还没触发柱网精简）。
        HallPillarTrim.ensureTrimmed(level);
        renovate(level, -1);
    }

    /** 新厅由 {@link ArenaBuilder} 放好后调用，baseY 为结构原点的世界高度。 */
    public static void applyAfterBuild(ServerLevel realm, int baseY) {
        renovate(realm, baseY);
    }

    private static void renovate(ServerLevel level, int forcedBaseY) {
        int baseY = forcedBaseY;
        if (baseY < level.getMinBuildHeight()) {
            int h = level.getHeight(Heightmap.Types.MOTION_BLOCKING,
                    ArenaBuilder.ORIGIN_X + CX, ArenaBuilder.ORIGIN_Z + 30);
            baseY = h - 1; // 中轴无遮挡：heightmap 是沙层(y0)上方第一格空气
        }
        if (baseY < level.getMinBuildHeight()) {
            LOGGER.warn("[Reno] 无法定位大厅地面，跳过装修");
            return;
        }

        int changed = 0;
        changed += entrance(level, baseY);
        changed += floorAndLights(level, baseY);
        changed += walls(level, baseY);
        changed += pillars(level, baseY);
        changed += throne(level, baseY);
        // 第二期：封顶、藻井、吊灯、王座浮雕、隐形补光（v2 新增）。
        HallGrandeur.applyAfterReno(level, baseY);

        SoulInvasionState.get(level).setHallRenoVersion(VERSION);
        LOGGER.info("[Reno] 王座厅装修完成 version={} baseY={} 改动 {} 格", VERSION, baseY, changed);
    }

    // ============================ 入口 ============================

    private static int entrance(ServerLevel w, int y0) {
        int n = 0;
        // 1) 拆掉门洞两侧厚重门垛（原门洞 x26-34，加宽到 x24-36）。
        for (int sx : new int[]{24, 25, 35, 36}) {
            for (int sz = 4; sz <= 5; sz++) {
                for (int ry = 1; ry <= 10; ry++) {
                    if (is(w, sx, y0 + ry, sz, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.POLISHED_BLACKSTONE)) {
                        setAir(w, sx, y0 + ry, sz);
                        n++;
                    }
                }
            }
        }
        // 2) 拆掉门前两道骨矮墩（x26/x34，z0-3，高2）。
        for (int sx : new int[]{26, 34}) {
            for (int sz = 0; sz <= 3; sz++) {
                for (int ry = 1; ry <= 2; ry++) {
                    if (is(w, sx, y0 + ry, sz, Blocks.BONE_BLOCK)) {
                        setAir(w, sx, y0 + ry, sz);
                        n++;
                    }
                }
            }
        }
        // 3) 新门柱包金：剩余墙端 x23 / x37 的 z4-5、y1-10。
        for (int sx : new int[]{23, 37}) {
            for (int sz = 4; sz <= 5; sz++) {
                for (int ry = 1; ry <= 10; ry++) {
                    n += repAny(w, sx, y0 + ry, sz, Blocks.GOLD_BLOCK,
                            Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.POLISHED_BLACKSTONE);
                }
            }
        }
        // 4) 金门楣（y11，横跨 x23-37；高出门洞，不挡通行）。
        for (int sx = 23; sx <= 37; sx++) {
            for (int sz = 4; sz <= 5; sz++) {
                BlockPos pos = pos(sx, y0 + 11, sz);
                if (w.getBlockState(pos).isAir()) {
                    w.setBlock(pos, Blocks.GOLD_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
                    n++;
                }
            }
        }
        // 5) 金门槛与门廊中轴地面（z0-5，x28-32）。
        for (int sz = 0; sz <= 5; sz++) {
            for (int sx = 28; sx <= 32; sx++) {
                n += repAny(w, sx, y0, sz, Blocks.GOLD_BLOCK,
                        RealmBlocks.SORROW_SAND.get(), Blocks.POLISHED_BLACKSTONE);
            }
        }
        return n;
    }

    // ===================== 金道 + 红毯 + 地灯 =====================

    private static int floorAndLights(ServerLevel w, int y0) {
        int n = 0;
        java.util.Set<Integer> lampZ = java.util.Set.of(10, 18, 26, 34, 42);
        for (int sz = Z_START; sz <= Z_END; sz++) {
            for (int dx = -3; dx <= 3; dx++) {
                int sx = CX + dx;
                // 沙层替换为金块（与地面同高，不形成台阶）。
                n += rep(w, sx, y0, sz, RealmBlocks.SORROW_SAND.get(), Blocks.GOLD_BLOCK);
                // 中轴 5 格红地毯，贴在金道之上。
                if (Math.abs(dx) <= 2) {
                    BlockPos carpet = pos(sx, y0 + 1, sz);
                    if (w.getBlockState(carpet).isAir()
                            && !w.getBlockState(pos(sx, y0, sz)).isAir()) {
                        w.setBlock(carpet, Blocks.RED_CARPET.defaultBlockState(), Block.UPDATE_CLIENTS);
                        n++;
                    }
                }
            }
            // 两侧嵌地荧石暖灯（与沙/金同层）。
            if (lampZ.contains(sz)) {
                for (int sx : new int[]{CX - 4, CX + 4}) {
                    n += rep(w, sx, y0, sz, RealmBlocks.SORROW_SAND.get(), Blocks.GLOWSTONE);
                }
            }
        }
        return n;
    }

    // ============================ 墙面 ============================

    private static int walls(ServerLevel w, int y0) {
        int n = 0;
        // 两侧墙内皮：左 x1、右 x59；z6-62。
        for (int sz = 6; sz <= 62; sz++) {
            for (int sx : new int[]{1, 59}) {
                n += rep(w, sx, y0 + 1, sz, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.GILDED_BLACKSTONE);
                n += rep(w, sx, y0 + 9, sz, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.GILDED_BLACKSTONE);
                if (sz % 8 == 4) { // z12,20,28,36,44,52,60
                    n += rep(w, sx, y0 + 5, sz, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.GOLD_BLOCK);
                    n += rep(w, sx, y0 + 10, sz, Blocks.POLISHED_BLACKSTONE, Blocks.GOLD_BLOCK);
                }
            }
        }
        // 前墙（门墙）室内一面 z5，门洞两侧剩余段。
        for (int sx = 2; sx <= 23; sx++) {
            n += rep(w, sx, y0 + 1, 5, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.GILDED_BLACKSTONE);
            n += rep(w, sx, y0 + 9, 5, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.GILDED_BLACKSTONE);
        }
        for (int sx = 37; sx <= 58; sx++) {
            n += rep(w, sx, y0 + 1, 5, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.GILDED_BLACKSTONE);
            n += rep(w, sx, y0 + 9, 5, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.GILDED_BLACKSTONE);
        }
        // 后墙内皮 z63。
        for (int sx = 2; sx <= 58; sx++) {
            n += rep(w, sx, y0 + 1, 63, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.GILDED_BLACKSTONE);
        }
        return n;
    }

    // ============================ 柱子 ============================

    private static int pillars(ServerLevel w, int y0) {
        int n = 0;
        for (int i = 0; i < LEFT_PILLARS.length; i++) {
            if (!KEEP.contains(i)) {
                continue;
            }
            int cx = LEFT_PILLARS[i][0];
            int cz = LEFT_PILLARS[i][1];
            for (int mirror = 0; mirror < 2; mirror++) {
                int ccx = mirror == 0 ? cx : 60 - cx;
                // 柱础四角包金（y1-2）；营火是 campfire，不会被匹配。
                for (int dx = -1; dx <= 1; dx += 2) {
                    for (int dz = -1; dz <= 1; dz += 2) {
                        for (int ry = 1; ry <= 2; ry++) {
                            n += rep(w, ccx + dx, y0 + ry, cz + dz,
                                    Blocks.POLISHED_BLACKSTONE, Blocks.GOLD_BLOCK);
                        }
                    }
                }
                // y10 束环整圈金。
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        n += repAny(w, ccx + dx, y0 + 10, cz + dz, Blocks.GOLD_BLOCK,
                                Blocks.POLISHED_BLACKSTONE, Blocks.BONE_BLOCK);
                    }
                }
                // y24 柱头顶层整圈金。
                for (int dx = -1; dx <= 1; dx++) {
                    for (int dz = -1; dz <= 1; dz++) {
                        n += rep(w, ccx + dx, y0 + 24, cz + dz,
                                Blocks.POLISHED_BLACKSTONE, Blocks.GOLD_BLOCK);
                    }
                }
            }
        }
        return n;
    }

    // ============================ 王座台 ============================

    private static int throne(ServerLevel w, int y0) {
        int n = 0;
        // 三级台阶的踏面（z43→y1，z44→y2，z45→y3），x27-33。
        int[][] treads = {{43, 1}, {44, 2}, {45, 3}};
        for (int[] t : treads) {
            for (int sx = 27; sx <= 33; sx++) {
                n += repAny(w, sx, y0 + t[1], t[0], Blocks.GOLD_BLOCK,
                        Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.CHISELED_POLISHED_BLACKSTONE);
            }
        }
        // 大台正面 z46：y1-2 砖面镶金，y3 雕纹围栏整排包金。
        for (int sx = 24; sx <= 36; sx++) {
            n += rep(w, sx, y0 + 1, 46, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.GILDED_BLACKSTONE);
            n += rep(w, sx, y0 + 2, 46, Blocks.POLISHED_BLACKSTONE_BRICKS, Blocks.GILDED_BLACKSTONE);
            n += rep(w, sx, y0 + 3, 46, Blocks.CHISELED_POLISHED_BLACKSTONE, Blocks.GOLD_BLOCK);
        }
        // 台基两侧 x24/x36 与背面 z58 的雕纹围栏整圈包金（y3）。
        for (int sz = 47; sz <= 58; sz++) {
            n += rep(w, 24, y0 + 3, sz, Blocks.CHISELED_POLISHED_BLACKSTONE, Blocks.GOLD_BLOCK);
            n += rep(w, 36, y0 + 3, sz, Blocks.CHISELED_POLISHED_BLACKSTONE, Blocks.GOLD_BLOCK);
        }
        for (int sx = 24; sx <= 36; sx++) {
            n += rep(w, sx, y0 + 3, 58, Blocks.CHISELED_POLISHED_BLACKSTONE, Blocks.GOLD_BLOCK);
        }
        // 王座本体边缘（x28-32 / z53-57 / y1-4 的外圈）包金。
        for (int sx = 28; sx <= 32; sx++) {
            for (int sz = 53; sz <= 57; sz++) {
                boolean edge = sx == 28 || sx == 32 || sz == 53 || sz == 57;
                if (!edge) {
                    continue;
                }
                for (int ry = 1; ry <= 4; ry++) {
                    n += repAny(w, sx, y0 + ry, sz, Blocks.GOLD_BLOCK,
                            Blocks.POLISHED_BLACKSTONE, Blocks.BONE_BLOCK,
                            Blocks.CHISELED_POLISHED_BLACKSTONE);
                }
            }
        }
        return n;
    }

    // ============================ 小工具 ============================

    private static BlockPos pos(int sx, int wy, int sz) {
        return new BlockPos(ArenaBuilder.ORIGIN_X + sx, wy, ArenaBuilder.ORIGIN_Z + sz);
    }

    private static boolean is(ServerLevel w, int sx, int wy, int sz, Block... types) {
        BlockState s = w.getBlockState(pos(sx, wy, sz));
        for (Block b : types) {
            if (s.is(b)) {
                return true;
            }
        }
        return false;
    }

    /** 当前方块等于 from 时替换为 to，返回 1；否则 0。 */
    private static int rep(ServerLevel w, int sx, int wy, int sz, Block from, Block to) {
        BlockPos p = pos(sx, wy, sz);
        if (w.getBlockState(p).is(from)) {
            w.setBlock(p, to.defaultBlockState(), Block.UPDATE_CLIENTS);
            return 1;
        }
        return 0;
    }

    /** 当前方块属于任一 from 时替换为 to，返回 1。 */
    private static int repAny(ServerLevel w, int sx, int wy, int sz, Block to, Block... froms) {
        BlockPos p = pos(sx, wy, sz);
        BlockState cur = w.getBlockState(p);
        for (Block f : froms) {
            if (cur.is(f)) {
                w.setBlock(p, to.defaultBlockState(), Block.UPDATE_CLIENTS);
                return 1;
            }
        }
        return 0;
    }

    private static void setAir(ServerLevel w, int sx, int wy, int sz) {
        w.setBlock(pos(sx, wy, sz), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
    }
}
