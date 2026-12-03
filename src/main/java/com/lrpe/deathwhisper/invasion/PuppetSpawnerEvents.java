package com.lrpe.deathwhisper.invasion;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.proto.ProtoEntities;
import com.lrpe.deathwhisper.undead.SkeletalPterosaur;
import com.lrpe.deathwhisper.story.StoryState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * 系统 B 定时增援：在收集期内，每隔 1 分钟（{@link #INTERVAL_TICKS}）在每个玩家的
 * 原版刷怪范围内、围绕玩家一圈生成 {@link #PUPPETS_PER_PLAYER} 个亡灵傀儡。
 *
 * <p>生成带取原版怪物刷怪距离（玩家 24 格外）的内圈，上限 48 格以保证落点始终在
 * 模拟距离内、区块已加载且傀儡能正常活动；落点用 MOTION_BLOCKING 高度图取地表，
 * 并要求站立空间无碰撞、脚下为固体方块。
 *
 * <p>计时用进程内静态计数器，重启后重新计时；它只控制生成节奏，不影响存档正确性。
 * 生效需同时满足两个前置条件：玩家已首次右键打开禁书、收到事件开始提示
 * （{@link StoryState#isStarted()}），且当前处于 {@link SoulInvasionState#isCollecting()}
 * 收集期；剧情开启前或入侵/终结期都不再增援。
 */
@EventBusSubscriber(modid = Deathwhisper.MODID)
public class PuppetSpawnerEvents {

    /** 生成间隔（tick）：1200 = 1 分钟。 */
    private static final int INTERVAL_TICKS = 1200;

    /** 每个玩家每次生成的傀儡数量。 */
    private static final int PUPPETS_PER_PLAYER = 3;

    /** 原版最小刷怪距离：玩家 24 格内不生成。 */
    private static final double MIN_SPAWN_RADIUS = 24.0;

    /** 生成半径上限：保证落在模拟距离内、区块已加载。 */
    private static final double MAX_SPAWN_RADIUS = 48.0;

    /** 单个傀儡寻找有效落点的最大尝试次数，避免在复杂地形上卡住。 */
    private static final int MAX_ATTEMPTS = 12;

    /** 每波放出的翼龙数量。 */
    private static final int PTEROSAURS_PER_WAVE = 2;

    /**
     * 单个玩家周围的同类上限：到了就不再增援。
     *
     * <p>原来每分钟无条件刷 3 傀儡 + 2 翼龙，挂机一小时就是 300 只，全部挤在玩家周边
     * 64~96 格里，主线程光跑 AI 和碰撞就掉帧 —— 这才是「摄魂条攒满那段时间越玩越卡」
     * 的主因。上限之内仍然照常增援，只是不让数量无限堆。
     */
    private static final int MAX_PUPPETS_AROUND = 12;

    /** 单个玩家周围的翼龙上限（翼龙是空中单位，渲染与寻路更贵，压得更低）。 */
    private static final int MAX_PTEROSAURS_AROUND = 6;

    /** 统计「玩家周围」的范围半径。 */
    private static final double CROWD_RADIUS = 96.0D;

    private static int tickCounter = 0;

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (++tickCounter < INTERVAL_TICKS) {
            return;
        }
        tickCounter = 0;

        MinecraftServer server = event.getServer();
        ServerLevel level = server.overworld();
        // 玩家首次右键打开禁书、收到事件开始提示之前，不生成任何傀儡
        if (!StoryState.get(level).isStarted()) {
            return;
        }
        // 仅收集期增援
        if (!SoulInvasionState.get(level).isCollecting()) {
            return;
        }
        // 每一波都是「3 只傀儡 + 2 只翼龙」；已经堆满上限的玩家跳过，避免人海拖慢主线程
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            if (countAround(level, player, UndeadPuppet.class) < MAX_PUPPETS_AROUND) {
                spawnAroundPlayer(level, player);
            }
            if (countAround(level, player, SkeletalPterosaur.class) < MAX_PTEROSAURS_AROUND) {
                spawnPterosaurs(level, player);
            }
        }
    }

    /** 玩家周围 {@link #CROWD_RADIUS} 格内的某种生物数量。 */
    private static <T extends net.minecraft.world.entity.Entity> int countAround(
            ServerLevel level, ServerPlayer player, Class<T> type) {
        return level.getEntitiesOfClass(type, player.getBoundingBox().inflate(CROWD_RADIUS)).size();
    }

    /** 围绕指定玩家生成 3 个傀儡；找不到有效落点的位置直接跳过。 */
    private static void spawnAroundPlayer(ServerLevel level, ServerPlayer player) {
        for (int i = 0; i < PUPPETS_PER_PLAYER; i++) {
            BlockPos pos = findValidPosition(level, player);
            if (pos != null) {
                ProtoEntities.UNDEAD_PUPPET.get().spawn(level, pos, MobSpawnType.NATURAL);
            }
        }
    }

    /**
     * 每一波都搭配放出 2 只骸骨翼龙。
     *
     * <p>翼龙是空中单位，落点取地表高度再抬高 6 格：这个高度在玩家视野边缘、又低于
     * 树冠以上，能看见它盘旋而不是突然出现在脚边。
     */
    private static void spawnPterosaurs(ServerLevel level, ServerPlayer player) {
        for (int i = 0; i < PTEROSAURS_PER_WAVE; i++) {
            for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
                double angle = level.random.nextDouble() * Math.PI * 2.0;
                double radius = MIN_SPAWN_RADIUS
                        + level.random.nextDouble() * (MAX_SPAWN_RADIUS - MIN_SPAWN_RADIUS);
                int x = Mth.floor(player.getX() + Math.cos(angle) * radius);
                int z = Mth.floor(player.getZ() + Math.sin(angle) * radius);
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) + 6;
                BlockPos pos = new BlockPos(x, y, z);
                if (level.noCollision(ProtoEntities.SKELETAL_PTEROSAUR.get().getSpawnAABB(x + 0.5, y, z + 0.5))) {
                    ProtoEntities.SKELETAL_PTEROSAUR.get().spawn(level, pos, MobSpawnType.EVENT);
                    break;
                }
            }
        }
    }

    /**
     * 调试入口：无视剧情与收集期限制，立刻按入侵潮规格放出一波
     * （5 傀儡 + 2 黑铠 + 3 翼龙 + 3 射手），与正式开门的敌潮一致。
     *
     * @return 实际生成数量
     */
    public static int debugWave(ServerLevel level, ServerPlayer player) {
        return InvasionManager.spawnInvasionWave(level, player.position());
    }

    /** 在玩家刷怪带内随机取环形位置，用高度图找地表并校验站立空间。 */
    private static BlockPos findValidPosition(ServerLevel level, ServerPlayer player) {
        for (int attempt = 0; attempt < MAX_ATTEMPTS; attempt++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0;
            double radius = MIN_SPAWN_RADIUS
                    + level.random.nextDouble() * (MAX_SPAWN_RADIUS - MIN_SPAWN_RADIUS);
            int x = Mth.floor(player.getX() + Math.cos(angle) * radius);
            int z = Mth.floor(player.getZ() + Math.sin(angle) * radius);
            int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
            BlockPos feet = new BlockPos(x, y, z);

            boolean clearSpace = level.noCollision(
                    ProtoEntities.UNDEAD_PUPPET.get().getSpawnAABB(x + 0.5, y, z + 0.5));
            boolean solidGround = level.getBlockState(feet.below()).isSolidRender(level, feet.below());
            if (clearSpace && solidGround) {
                return feet;
            }
        }
        return null;
    }
}
