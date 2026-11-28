package com.lrpe.deathwhisper.invasion;

import com.lrpe.deathwhisper.Deathwhisper;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * 入侵期的定时播报与兜底。
 *
 * <ul>
 *   <li>{@link #schedule} 登记若干秒后要执行的播报（首领大字消失后才公布门坐标）；</li>
 *   <li>每 20 tick 检查：阶段已进入侵期但首领还没生成（例如旧存档或生成失败）时补生成一次。</li>
 * </ul>
 */
@EventBusSubscriber(modid = Deathwhisper.MODID)
public final class InvasionAnnouncer {

    /** 待执行的延迟任务。 */
    private record Task(MinecraftServer server, int dueTick, Runnable action) {
    }

    private static final List<Task> QUEUE = new ArrayList<>();

    private InvasionAnnouncer() {
    }

    /** 在 {@code delayTicks} 之后执行一次 {@code action}。 */
    public static void schedule(MinecraftServer server, int delayTicks, Runnable action) {
        QUEUE.add(new Task(server, server.getTickCount() + delayTicks, action));
    }

    /** 在聊天区广播入侵之门的坐标。 */
    public static void broadcastGate(MinecraftServer server, BlockPos gate) {
        if (gate == null) {
            return;
        }
        Component message = Component.translatable(
                "deathwhisper.invasion.gate",
                gate.getX(), gate.getY(), gate.getZ())
                .withStyle(ChatFormatting.LIGHT_PURPLE);
        server.getPlayerList().broadcastSystemMessage(message, false);
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        int now = server.getTickCount();

        // 1) 到期播报（先清掉已经关服残留的任务，避免队列越积越多）
        Iterator<Task> it = QUEUE.iterator();
        while (it.hasNext()) {
            Task task = it.next();
            if (task.server() != server) {
                if (!task.server().isRunning()) {
                    it.remove();
                }
                continue;
            }
            if (now < task.dueTick()) {
                continue;
            }
            it.remove();
            task.action().run();
        }

        // 2) 兜底：入侵期却没有首领（旧存档 / 首次生成失败）
        if (now % 20 != 0) {
            return;
        }
        SoulInvasionState state = SoulInvasionState.get(server.overworld());
        if (state.isInvasion() && !state.isBossSpawned()) {
            InvasionManager.spawnBossOnce(server, state);
        }
    }
}
