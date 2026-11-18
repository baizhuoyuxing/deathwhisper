package com.lrpe.magiccloak.invasion;

import com.lrpe.magiccloak.MagicCloak;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * 日常结算：每过一个游戏日（24000 tick），全局摄魂进度被动 +{@link SoulInvasionState#DAILY_ACCRUAL}。
 *
 * <p>和取魂不同，这是一条「慢速保底」通道——即使玩家一直不清理傀儡，
 * 灵魂也会随着时间自然累积，最终仍会逼近入侵阈值。
 * 实际的状态修改与封顶/触发入侵都交给 {@link SoulInvasionState#accrueDailySouls(long)}。
 */
@EventBusSubscriber(modid = MagicCloak.MODID)
public final class SoulDailyAccrual {

    private SoulDailyAccrual() {
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        ServerLevel overworld = event.getServer().overworld();
        long day = overworld.getDayTime() / 24000L;
        SoulInvasionState.get(overworld).accrueDailySouls(day);
    }
}
