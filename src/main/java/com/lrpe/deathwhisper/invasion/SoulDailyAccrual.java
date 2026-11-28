package com.lrpe.deathwhisper.invasion;

import com.lrpe.deathwhisper.Deathwhisper;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * 日常结算：每过一个游戏日（24000 tick），全局摄魂进度被动 +{@link SoulInvasionState#DAILY_ACCRUAL}。
 *
 * <p>和取魂不同，这是一条「慢速保底」通道——即使玩家一直不清理傀儡，
 * 灵魂也会随着时间自然累积，最终仍会逼近入侵阈值。
 * 状态修改与封顶在 {@link SoulInvasionState#accrueDailySouls(long)} 里完成；
 * 若这一步刚好填满摄魂条，同样走与傀儡取魂一致的触发流程（入侵潮 + 传送门 + 首领登场）。
 */
@EventBusSubscriber(modid = Deathwhisper.MODID)
public final class SoulDailyAccrual {

    private SoulDailyAccrual() {
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel overworld = event.getServer().overworld();
        long day = overworld.getDayTime() / 24000L;
        SoulInvasionState state = SoulInvasionState.get(overworld);
        if (!state.accrueDailySouls(day)) {
            return;
        }
        // 日常累积填满：以在线玩家为入侵中心，无人在线时退回世界出生点
        List<ServerPlayer> players = event.getServer().getPlayerList().getPlayers();
        BlockPos center = players.isEmpty()
                ? overworld.getSharedSpawnPos()
                : players.get(0).blockPosition();
        InvasionManager.trigger(overworld, center);
    }
}
