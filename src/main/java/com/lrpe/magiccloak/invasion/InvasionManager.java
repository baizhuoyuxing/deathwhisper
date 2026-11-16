package com.lrpe.magiccloak.invasion;

import com.lrpe.magiccloak.proto.ProtoEntities;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;

/**
 * 系统 B 入侵触发：灵魂进度满后，在主世界生成亡灵潮、开启通往亡灵领域的主传送门占位，
 * 并向所有玩家广播入侵开始。
 *
 * <p>本阶段先实现"亡灵潮 + 传送门占位 + 状态机进入入侵期"的闭环：
 * 亡灵潮混合原版僵尸与模组亡灵傀儡；主传送门暂用长寿命的纯动画能量体占位，
 * 正式的维度入口与首领复活在阶段 4/5 接入。
 */
public class InvasionManager {

    /** 一波亡灵的数量。 */
    private static final int WAVE_SIZE = 10;
    /** 亡灵在触发点周围生成的最小/最大半径。 */
    private static final double MIN_RADIUS = 5.0;
    private static final double MAX_RADIUS = 10.0;
    /** 主传送门占位寿命（tick）：10 秒。 */
    private static final int MAIN_PORTAL_LIFETIME = 200;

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

    /** 主传送门占位：在触发点旁生成一个长寿命的纯动画能量体。 */
    private static void buildMainPortal(ServerLevel level, BlockPos center) {
        BlockPos at = center.offset(2, 0, 0);
        SoulPortalEntity portal = new SoulPortalEntity(
                ProtoEntities.SOUL_PORTAL.get(), level,
                at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        portal.setLifetime(MAIN_PORTAL_LIFETIME);
        level.addFreshEntity(portal);
    }

    private static void broadcastInvasion(ServerLevel level) {
        Component message = Component.literal("亡语降临：亡灵入侵开始了！")
                .withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD);
        for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
            player.displayClientMessage(message, true);
        }
    }
}
