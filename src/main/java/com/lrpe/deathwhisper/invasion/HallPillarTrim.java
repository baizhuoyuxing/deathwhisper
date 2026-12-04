package com.lrpe.deathwhisper.invasion;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.realm.RealmDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.Set;

/**
 * 王座厅柱网的运行时精简。
 *
 * <p>原始结构 {@code throne_hall.nbt} 在大厅两侧各摆了 11 根 3×3、20 格高的骨柱，
 * 近战绕柱时非常挡视野。这里在不改动 nbt 的前提下，对已经放进世界的大厅做一次
 * 幂等改造：
 * <ul>
 *   <li><b>改少</b>：每侧只保留索引 {@link #KEEP} 的 4 根（z≈13/18/28/40），
 *       其余整根拆除；王座战斗区 z≥42（索引 7~10）的柱子全部移除；</li>
 *   <li><b>改小</b>：保留的柱子把 3×3 骨身削成中心 1×1，柱础（y1~2）、
 *       高处束环（y10）和柱头（y23~24）原样保留。</li>
 * </ul>
 *
 * <p>拆除时只认 {@link Blocks#BONE_BLOCK} 与 {@link Blocks#POLISHED_BLACKSTONE}：
 * 地板/墙/王座台基用的是 {@code polished_blackstone_bricks}，王座雕花是
 * {@code chiseled_polished_blackstone}，营火是 {@code campfire}，都不会被误删。
 * 每根柱最低骨块之下的两级黑石柱础（也承托着营火）一律保留。
 *
 * <p>版本号存在 {@link SoulInvasionState#getHallTrimVersion()}：新厅摆好后强制执行一次；
 * 老存档在玩家走近厅门时补执行一次。调整规则后把 {@link #VERSION} +1 即可对老档重跑。
 */
@EventBusSubscriber(modid = Deathwhisper.MODID)
public final class HallPillarTrim {

    private static final Logger LOGGER = LoggerFactory.getLogger("deathwhisper/HallTrim");

    /** 当前精简规则版本；写入存档，>= 此值表示无需再跑。v3：删门口最近的一对；v4：删中轴门内巨柱。 */
    public static final int VERSION = 4;

    /**
     * 左半厅 11 根柱的中心（结构坐标 x,z），按从入口到王座的顺序。
     * 右半厅按 x' = 60 - x 镜像。
     */
    private static final int[][] LEFT_PILLARS = {
            {24, 13}, // 0 保留
            {19, 15}, // 1 删
            {14, 18}, // 2 保留
            {11, 23}, // 3 删
            {9, 28},  // 4 保留
            {8, 34},  // 5 删
            {9, 40},  // 6 保留（最后一根，位于王座台侧前方）
            {11, 45}, // 7 删（王座战斗区）
            {14, 50}, // 8 删
            {19, 53}, // 9 删
            {24, 55}  // 10 删（王座框旁）
    };

    /** 保留并削细的柱索引；其余拆除柱身。v3 只留最后一对（z40）。 */
    private static final Set<Integer> KEEP = Set.of(6);

    /**
     * 连柱础、包金、束环一起彻底清除的柱索引（用于门口遮挡视野的柱）。
     * 仅这些柱删除 y1~2 的柱础；其他已拆柱保留矮础以承托营火/形成遗址层次。
     */
    private static final Set<Integer> FULL_REMOVE = Set.of(0, 2, 4);

    /**
     * 中轴门内那根 3×3 骨柱（结构坐标 x29~31 / z11~13）——不在两侧柱列里，单独处理。
     * 它正挡在门口正中央的红毯通道上，整体（含柱础）拆除。
     */
    private static final int[] CENTER_PILLAR = {30, 12};

    /** 玩家 z 到达此值（接近厅门）后才处理，避免在前置广场强制加载整厅区块。 */
    private static final int TRIGGER_Z = -8;

    private HallPillarTrim() {
    }

    /**
     * 已确认处理完的维度：之后每个 tick 直接返回。
     *
     * <p>三个「老存档补跑」pass 都挂在 PlayerTick 上，玩家站在厅里时每 tick 都要取一次
     * SavedData 再比版本号；做完以后这笔开销纯属浪费，用一个维度引用短路掉。
     */
    private static ServerLevel settledLevel = null;

    /** 老存档补执行：厅已建好、版本落后，且玩家走进厅门附近时跑一次。 */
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
        if (!level.dimension().equals(RealmDimensions.UNDEAD_REALM)) {
            return;
        }
        if (player.getZ() < TRIGGER_Z) {
            return;
        }
        ensureTrimmed(level);
    }

    /** 老存档补执行：厅已建好、版本落后时跑一次；已完成则立即返回。 */
    public static void ensureTrimmed(ServerLevel level) {
        if (level == settledLevel) {
            return;
        }
        SoulInvasionState state = SoulInvasionState.get(level);
        if (!state.isArenaBuilt() || state.getHallTrimVersion() >= VERSION) {
            settledLevel = level;
            return;
        }
        trimNow(level);
    }

    /** 新厅刚由 {@link ArenaBuilder} 放置完成时调用：无视版本强制执行（重建后也是粗柱）。 */
    public static void trimAfterBuild(ServerLevel realm) {
        trimNow(realm);
    }

    /** 执行一轮精简并写入版本号；所有删除都按当前方块类型判断，天然幂等。 */
    private static void trimNow(ServerLevel realm) {
        SoulInvasionState state = SoulInvasionState.get(realm);
        int changed = 0;
        for (int i = 0; i < LEFT_PILLARS.length; i++) {
            int cx = LEFT_PILLARS[i][0];
            int cz = LEFT_PILLARS[i][1];
            boolean thin = KEEP.contains(i);
            boolean fullRemove = !thin && FULL_REMOVE.contains(i);
            // 左、右（镜像）两根。
            changed += processPillar(realm, ArenaBuilder.ORIGIN_X + cx, cz, thin, fullRemove);
            changed += processPillar(realm, ArenaBuilder.ORIGIN_X + (60 - cx), cz, thin, fullRemove);
        }
        // 中轴门内巨柱：整根连柱础清除。
        changed += processPillar(realm, ArenaBuilder.ORIGIN_X + CENTER_PILLAR[0], CENTER_PILLAR[1], false, true);
        state.setHallTrimVersion(VERSION);
        LOGGER.info("[Arena] 柱网精简完成 version={}，改动方块 {} 个", VERSION, changed);
    }

    /**
     * 处理单根柱。
     *
     * @param worldCx   柱中心世界 x
     * @param worldCz   柱中心世界 z（{@link ArenaBuilder#ORIGIN_Z}=0，结构 z 即世界 z）
     * @param thin      true=保留并削成中心 1×1；false=拆除骨身/束环/柱头（保留两级柱础）
     * @param fullRemove true=连 y1~2 柱础与装修包金一起彻底清除（用于门口挡视野的柱）
     * @return 实际改动的方块数
     */
    private static int processPillar(ServerLevel level, int worldCx, int worldCz,
                                     boolean thin, boolean fullRemove) {
        int minY = Integer.MAX_VALUE;
        int maxY = Integer.MIN_VALUE;

        // 先在 3×3 footprint 内找骨身的最低/最高 y。
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                for (int y = level.getMinBuildHeight(); y < level.getMaxBuildHeight(); y++) {
                    BlockState state = level.getBlockState(new BlockPos(worldCx + dx, y, worldCz + dz));
                    if (state.is(Blocks.BONE_BLOCK)) {
                        minY = Math.min(minY, y);
                        maxY = Math.max(maxY, y);
                    }
                }
            }
        }
        if (minY == Integer.MAX_VALUE && !fullRemove) {
            // 这根柱已经没有骨块（可能已拆过），无需处理。
            return 0;
        }

        // 骨身结构上从 y3 开始，故最低骨块 -2 即柱础底层 y1；找不到骨时给个保守范围。
        int bottomY = minY == Integer.MAX_VALUE ? level.getMinBuildHeight() : minY - 2;
        int topY = maxY == Integer.MIN_VALUE ? bottomY + 24 : maxY + 2;

        int changed = 0;
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                boolean center = dx == 0 && dz == 0;
                if (thin && center) {
                    continue; // 保留柱的中心骨列。
                }
                // 削细只处理骨身（y3 起）；彻底清除才向下覆盖柱础 y1~2。
                int fromY = fullRemove ? bottomY : Math.max(bottomY + 2, minY);
                for (int y = fromY; y <= topY; y++) {
                    BlockPos pos = new BlockPos(worldCx + dx, y, worldCz + dz);
                    BlockState state = level.getBlockState(pos);
                    boolean bone = state.is(Blocks.BONE_BLOCK);
                    boolean polished = state.is(Blocks.POLISHED_BLACKSTONE);
                    boolean gold = state.is(Blocks.GOLD_BLOCK);
                    if (thin) {
                        // 削细：只去外圈骨身；高处束环/柱头/包金保留。
                        if (bone) {
                            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                            changed++;
                        }
                    } else if (fullRemove) {
                        // 门口柱彻底清除：骨、黑石、装修金块都拆；营火/地毯/灯不在匹配集合，保留。
                        if (bone || polished || gold) {
                            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                            changed++;
                        }
                    } else {
                        // 普通拆除：骨身、束环、柱头去掉；y1~2 柱础保留（承托营火/遗址层次）。
                        if (bone || polished) {
                            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
                            changed++;
                        }
                    }
                }
            }
        }
        return changed;
    }
}
