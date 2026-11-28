package com.lrpe.deathwhisper.invasion;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.network.SoulProgressPayload;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 摄魂进度广播：每秒（20 tick）把全局灵魂进度推给所有在线玩家，供 HUD 画条。
 *
 * <p>只在收集期且进度大于 0 时标记为可见；进入入侵期后自动收起，避免挡住 Boss 血条。
 */
@EventBusSubscriber(modid = Deathwhisper.MODID)
public final class SoulProgressBroadcaster {

    private SoulProgressBroadcaster() {
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 20 != 0) {
            return;
        }
        ServerLevel overworld = event.getServer().overworld();
        SoulInvasionState state = SoulInvasionState.get(overworld);
        boolean show = state.isCollecting() && state.getProgress() > 0;
        PacketDistributor.sendToAllPlayers(new SoulProgressPayload(
                state.getProgress(),
                SoulInvasionState.INVASION_THRESHOLD,
                state.getPhase().ordinal(),
                show));
    }
}
