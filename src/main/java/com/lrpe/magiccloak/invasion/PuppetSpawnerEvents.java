package com.lrpe.magiccloak.invasion;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.proto.ProtoEntities;
import com.lrpe.magiccloak.story.StoryState;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.Heightmap;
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
@EventBusSubscriber(modid = MagicCloak.MODID)
public class PuppetSpawnerEvents {

    /** 生成间隔（tick）：1200 = 1 分钟。 */
    private static final int INTERVAL_TICKS = 1200;

    /** 每个玩家每次生成的傀儡数量。 */
    private static final int PUPPETS_PER_PLAYER = 6;

    /** 原版最小刷怪距离：玩家 24 格内不生成。 */
    private static final double MIN_SPAWN_RADIUS = 24.0;

    /** 生成半径上限：保证落在模拟距离内、区块已加载。 */
    private static final double MAX_SPAWN_RADIUS = 48.0;

    /** 单个傀儡寻找有效落点的最大尝试次数，避免在复杂地形上卡住。 */
    private static final int MAX_ATTEMPTS = 12;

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
        for (ServerPlayer player : server.getPlayerList().getPlayers()) {
            spawnAroundPlayer(level, player);
        }
    }

    /** 围绕指定玩家生成 6 个傀儡；找不到有效落点的位置直接跳过。 */
    private static void spawnAroundPlayer(ServerLevel level, ServerPlayer player) {
        for (int i = 0; i < PUPPETS_PER_PLAYER; i++) {
            BlockPos pos = findValidPosition(level, player);
            if (pos != null) {
                ProtoEntities.UNDEAD_PUPPET.get().spawn(level, pos, MobSpawnType.NATURAL);
            }
        }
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
