package com.lrpe.magiccloak.undead;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.invasion.SoulInvasionState;
import com.lrpe.magiccloak.invasion.UndeadPuppet;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

/**
 * 终局封锁：首领被击杀、入侵状态机进入终结期之后，本模组的亡灵不再出现在任何维度。
 *
 * <p>覆盖自然生成、刷怪蛋与结构放置；模组自身的刷怪逻辑（傀儡定时刷新等）
 * 另有 {@code isCollecting()} 判定，这里只是兜住所有外部生成途径。
 */
@EventBusSubscriber(modid = MagicCloak.MODID)
public final class MobSpawnSuppressor {

    private MobSpawnSuppressor() {
    }

    @SubscribeEvent
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        Entity entity = event.getEntity();
        if (!(entity instanceof UndeadPuppet
                || entity instanceof WraithArcher
                || entity instanceof BlackguardTitan
                || entity instanceof Necromancer)) {
            return;
        }
        ServerLevel level = event.getLevel().getLevel();
        if (!SoulInvasionState.get(level).isFinished()) {
            return;
        }
        event.setSpawnCancelled(true);
    }
}
