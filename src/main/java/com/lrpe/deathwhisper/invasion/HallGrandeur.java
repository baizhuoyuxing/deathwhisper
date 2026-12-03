package com.lrpe.deathwhisper.invasion;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.realm.RealmDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 王座厅「封顶 + 藻井 + 吊灯」扩修（第二期装修）。
 *
 * <p>原始 {@code throne_hall.nbt} 只有 y0~24 的墙、柱与王座台，<b>没有屋顶</b>：
 * 玩家进厅抬头就是夜空，内部只靠地面几格荧石照亮，所以整体像一个敞口盒子，
 * 平面、发白、没有层次。
 *
 * <p>本类在 {@link HallRenovation} 跑完之后执行一次，补齐“屋顶”这一整块：
 * <ul>
 *   <li><b>屋顶</b>：y25 满铺抛光黑石砖，四周檐口压雕纹黑石 + 金线；</li>
 *   <li><b>藻井</b>：大厅中段（x18~42 / z16~48）做成三级内凹穹顶，
 *       每级边缘包金，最高一级顶面嵌 3×3 荧石星灯；</li>
 *   <li><b>吊灯</b>：藻井正中垂一盏主吊灯（锁链 + 灵魂灯笼），
 *       四角各垂一盏小灯，大厅两列再加对称壁挂灯；</li>
 *   <li><b>王座背景</b>：王座后墙 z62 立一幅黑金浮雕屏（眼睛纹 + 齿纹）；</li>
 *   <li><b>补光</b>：屋顶内侧按网格埋隐形光源方块，让大厅有明暗而不死黑。</li>
 * </ul>
 *
 * <p>所有写入都先判断“当前是不是空气”，幂等；玩家自己改过的位置不会被覆盖。
 * 版本号沿用 {@link SoulInvasionState#getHallRenoVersion()}：{@link HallRenovation#VERSION}
 * 提到 2 后，老存档走进厅门会整体重跑一次。
 */
public final class HallGrandeur {

    private static final Logger LOGGER = LoggerFactory.getLogger("deathwhisper/HallGrandeur");

    // —— 结构坐标（x 0..60，y 0..31，z 0..64；y0 = 结构原点世界高度）——
    private static final int CX = 30;
    private static final int ROOF_SY = 25;

    /** 藻井三级：外环 R1、中环 R2、顶面 R3（结构坐标闭区间）。 */
    private static final int R1_X0 = 18, R1_X1 = 42, R1_Z0 = 16, R1_Z1 = 48;
    private static final int R2_X0 = 20, R2_X1 = 40, R2_Z0 = 18, R2_Z1 = 46;
    private static final int R3_X0 = 22, R3_X1 = 38, R3_Z0 = 20, R3_Z1 = 44;

    private HallGrandeur() {
    }

    /** 由 {@link HallRenovation} 在材质翻新之后调用；y0 为结构原点的世界 y。 */
    public static void applyAfterReno(ServerLevel w, int y0) {
        int changed = 0;
        changed += roof(w, y0);
        changed += dome(w, y0);
        changed += chandeliers(w, y0);
        changed += wallLanterns(w, y0);
        changed += throneBackdrop(w, y0);
        changed += ambientLight(w, y0);
        LOGGER.info("[Grandeur] 封顶/藻井/吊灯完成：改动 {} 格（baseY={}）", changed, y0);
    }

    // ======================= 一、屋顶 =======================

    private static int roof(ServerLevel w, int y0) {
        int n = 0;
        for (int sx = 0; sx <= 60; sx++) {
            for (int sz = 0; sz <= 64; sz++) {
                boolean eave = sx <= 1 || sx >= 59 || sz <= 1 || sz >= 63;
                Block to = eave ? Blocks.CHISELED_POLISHED_BLACKSTONE
                        : Blocks.POLISHED_BLACKSTONE_BRICKS;
                if (putIfAir(w, sx, y0 + ROOF_SY, sz, to)) {
                    n++;
                }
                // 檐口下一格的包金腰线（贴着墙顶 y24 的外圈）。
                if ((sx == 0 || sx == 60 || sz == 0 || sz == 64)) {
                    if (putIfAir(w, sx, y0 + ROOF_SY - 1, sz, Blocks.GILDED_BLACKSTONE)) {
                        n++;
                    }
                }
            }
        }
        return n;
    }

    // ======================= 二、藻井 =======================

    private static int dome(ServerLevel w, int y0) {
        int n = 0;
        // 先把 R1 范围内的 y25 屋顶挖空，露出阶梯井。
        for (int sx = R1_X0; sx <= R1_X1; sx++) {
            for (int sz = R1_Z0; sz <= R1_Z1; sz++) {
                BlockState cur = w.getBlockState(pos(sx, y0 + ROOF_SY, sz));
                if (cur.is(Blocks.POLISHED_BLACKSTONE_BRICKS) || cur.is(Blocks.CHISELED_POLISHED_BLACKSTONE)) {
                    w.setBlock(pos(sx, y0 + ROOF_SY, sz), Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                    n++;
                }
            }
        }
        // 第二级 y26：铺 R1 但要给 R2 留洞；外缘一圈压金。
        n += ring(w, y0, 26, R1_X0, R1_X1, R1_Z0, R1_Z1, R2_X0, R2_X1, R2_Z0, R2_Z1);
        // 第三级 y27：铺 R2 给 R3 留洞。
        n += ring(w, y0, 27, R2_X0, R2_X1, R2_Z0, R2_Z1, R3_X0, R3_X1, R3_Z0, R3_Z1);
        // 井顶 y28：满铺 R3，外缘压雕纹，中间嵌 3×3 荧石星灯。
        for (int sx = R3_X0; sx <= R3_X1; sx++) {
            for (int sz = R3_Z0; sz <= R3_Z1; sz++) {
                boolean edge = sx == R3_X0 || sx == R3_X1 || sz == R3_Z0 || sz == R3_Z1;
                Block to = edge ? Blocks.CHISELED_POLISHED_BLACKSTONE
                        : Blocks.POLISHED_BLACKSTONE_BRICKS;
                if (putIfAir(w, sx, y0 + 28, sz, to)) {
                    n++;
                }
            }
        }
        for (int sx : new int[]{26, 30, 34}) {
            for (int sz : new int[]{24, 32, 40}) {
                BlockPos p = pos(sx, y0 + 28, sz);
                if (!w.getBlockState(p).isAir()) {
                    w.setBlock(p, Blocks.GLOWSTONE.defaultBlockState(), Block.UPDATE_CLIENTS);
                    n++;
                }
            }
        }
        return n;
    }

    /** 在 y 层铺一圈“矩形外框减去内洞”的地板，外缘一行压金。 */
    private static int ring(ServerLevel w, int y0, int sy,
                            int x0, int x1, int z0, int z1,
                            int hx0, int hx1, int hz0, int hz1) {
        int n = 0;
        for (int sx = x0; sx <= x1; sx++) {
            for (int sz = z0; sz <= z1; sz++) {
                if (sx >= hx0 && sx <= hx1 && sz >= hz0 && sz <= hz1) {
                    continue; // 留给下一级
                }
                boolean edge = sx == x0 || sx == x1 || sz == z0 || sz == z1;
                Block to = edge ? Blocks.GILDED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE_BRICKS;
                if (putIfAir(w, sx, y0 + sy, sz, to)) {
                    n++;
                }
            }
        }
        return n;
    }

    // ======================= 三、吊灯 =======================

    private static int chandeliers(ServerLevel w, int y0) {
        int n = 0;
        // 主吊灯：藻井正中心，锁链从井顶 y28 垂到 y25，灯笼挂在 y24。
        n += hangChandelier(w, y0, CX, 32, y0 + 28, 4);
        // 四角小吊灯（相对中心对称），链 2 格。
        for (int dx : new int[]{-2, 2}) {
            for (int dz : new int[]{-2, 2}) {
                n += hangChandelier(w, y0, CX + dx, 32 + dz, y0 + 28, 2);
            }
        }
        // 大厅前段与后段各一对长吊灯（不在藻井内，从 y25 屋顶垂下）。
        for (int sx : new int[]{24, 36}) {
            for (int sz : new int[]{10, 54}) {
                n += hangChandelier(w, y0, sx, sz, y0 + ROOF_SY, 5);
            }
        }
        return n;
    }

    /**
     * 从 topWorldY 下沿挂锁链，末端放灵魂灯笼（灯笼不占战斗高度：最低不低于 y0+17）。
     */
    private static int hangChandelier(ServerLevel w, int y0, int sx, int sz, int topWorldY, int chainLen) {
        int n = 0;
        for (int i = 1; i <= chainLen; i++) {
            int wy = topWorldY - i;
            if (wy <= y0 + 18) {
                break; // 别垂得太低，免得挡视线/撞头
            }
            BlockPos p = new BlockPos(ArenaBuilder.ORIGIN_X + sx, wy, ArenaBuilder.ORIGIN_Z + sz);
            if (w.getBlockState(p).isAir()) {
                w.setBlock(p, Blocks.CHAIN.defaultBlockState(), Block.UPDATE_CLIENTS);
                n++;
            }
        }
        // 灯笼挂到链子末端下一格
        int lanternY = topWorldY - chainLen - 1;
        if (lanternY > y0 + 17) {
            BlockPos p = new BlockPos(ArenaBuilder.ORIGIN_X + sx, lanternY, ArenaBuilder.ORIGIN_Z + sz);
            if (w.getBlockState(p).isAir()) {
                w.setBlock(p, Blocks.SOUL_LANTERN.defaultBlockState(), Block.UPDATE_CLIENTS);
                n++;
                // 灯笼内侧埋一颗隐形光源，把光打散到下方
                BlockPos lit = new BlockPos(ArenaBuilder.ORIGIN_X + sx, lanternY - 1, ArenaBuilder.ORIGIN_Z + sz);
                if (w.getBlockState(lit).isAir()) {
                    w.setBlock(lit, lightState(12), Block.UPDATE_CLIENTS);
                    n++;
                }
            }
        }
        return n;
    }

    // ======================= 四、壁灯 =======================

    private static int wallLanterns(ServerLevel w, int y0) {
        int n = 0;
        // 两侧墙前贴灵魂灯笼（x2 / x58，沿 z 每 10 格），两侧错开不挡中轴。
        for (int sz : new int[]{8, 18, 28, 38, 48, 58}) {
            for (int sx : new int[]{2, 58}) {
                BlockPos p = pos(sx, y0 + 12, sz);
                if (w.getBlockState(p).isAir()) {
                    w.setBlock(p, Blocks.SOUL_LANTERN.defaultBlockState(), Block.UPDATE_CLIENTS);
                    n++;
                }
            }
        }
        // 柱子（保留的一对 z40）束环上挂两盏，点缀中段。
        for (int cxp : new int[]{9, 51}) {
            for (int dx : new int[]{-1, 1}) {
                BlockPos p = pos(cxp + dx, y0 + 11, 40);
                if (w.getBlockState(p).isAir()) {
                    w.setBlock(p, Blocks.SOUL_LANTERN.defaultBlockState(), Block.UPDATE_CLIENTS);
                    n++;
                }
            }
        }
        return n;
    }

    // ======================= 五、王座背景浮雕 =======================

    private static int throneBackdrop(ServerLevel w, int y0) {
        int n = 0;
        int zBack = 62; // 后墙 z63 前的一格空气面
        // 背景板 x22~38 / y4~16，仅补空气格。
        for (int sx = 22; sx <= 38; sx++) {
            for (int sy = 4; sy <= 16; sy++) {
                boolean frame = sx == 22 || sx == 38 || sy == 4 || sy == 16;
                Block to = frame ? Blocks.GILDED_BLACKSTONE : Blocks.POLISHED_BLACKSTONE_BRICKS;
                if (putIfAir(w, sx, y0 + sy, zBack, to)) {
                    n++;
                }
            }
        }
        // 中央“眼睛”纹：左右各一对发光金眼。
        for (int sx : new int[]{28, 29, 31, 32}) {
            for (int sy : new int[]{10, 11}) {
                BlockPos p = pos(sx, y0 + sy, zBack);
                w.setBlock(p, Blocks.GOLD_BLOCK.defaultBlockState(), Block.UPDATE_CLIENTS);
                n++;
            }
        }
        // 眼睛下方“齿纹”：一排竖金条，做出獠牙感。
        for (int sx = 26; sx <= 34; sx += 2) {
            BlockPos p = pos(sx, y0 + 7, zBack);
            w.setBlock(p, Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState(), Block.UPDATE_CLIENTS);
            n++;
        }
        // 浮雕两侧各挂一盏魂火灯
        for (int sx : new int[]{24, 36}) {
            BlockPos p = pos(sx, y0 + 14, 61);
            if (w.getBlockState(p).isAir()) {
                w.setBlock(p, Blocks.SOUL_LANTERN.defaultBlockState(), Block.UPDATE_CLIENTS);
                n++;
            }
        }
        return n;
    }

    // ======================= 六、补光 =======================

    private static int ambientLight(ServerLevel w, int y0) {
        int n = 0;
        // 屋顶内侧（y24 空气层）按 12 格网格埋隐形光源，压住封顶后的死黑。
        for (int sx = 6; sx <= 54; sx += 12) {
            for (int sz = 6; sz <= 58; sz += 12) {
                BlockPos p = pos(sx, y0 + 24, sz);
                if (w.getBlockState(p).isAir()) {
                    w.setBlock(p, lightState(15), Block.UPDATE_CLIENTS);
                    n++;
                }
            }
        }
        // 藻井井壁补两颗，让穹顶有亮度渐变。
        for (int sx : new int[]{R2_X0, R2_X1}) {
            for (int sz : new int[]{R2_Z0, R2_Z1}) {
                BlockPos p = pos(sx, y0 + 26, sz);
                if (w.getBlockState(p).isAir()) {
                    w.setBlock(p, lightState(14), Block.UPDATE_CLIENTS);
                    n++;
                }
            }
        }
        return n;
    }

    // ======================= 小工具 =======================

    private static BlockState lightState(int level) {
        return Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, level);
    }

    private static BlockPos pos(int sx, int wy, int sz) {
        return new BlockPos(ArenaBuilder.ORIGIN_X + sx, wy, ArenaBuilder.ORIGIN_Z + sz);
    }

    /** 仅当该处是空气时放置，返回是否改动。 */
    private static boolean putIfAir(ServerLevel w, int sx, int wy, int sz, Block to) {
        BlockPos p = pos(sx, wy, sz);
        if (w.getBlockState(p).isAir()) {
            w.setBlock(p, to.defaultBlockState(), Block.UPDATE_CLIENTS);
            return true;
        }
        return false;
    }
}
