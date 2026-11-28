package com.lrpe.deathwhisper.undead;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.invasion.SoulInvasionState;
import com.lrpe.deathwhisper.invasion.UndeadPuppet;
import com.lrpe.deathwhisper.realm.RealmDimensions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

/**
 * 终局封锁：首领被击杀、入侵状态机进入终结期之后，主世界等维度的本模组亡灵不再生成。
 *
 * <p>例外：亡灵领域（死寂荒原）是通关后仍开放的常驻刷取区域，傀儡、射手、黑铠、翼龙
 * 在该维度继续放行；亡灵法师（Boss）不在豁免之列。
 *
 * <p>覆盖自然生成、刷怪蛋与结构放置；模组自身的刷怪逻辑（傀儡定时刷新等）
 * 另有 {@code isCollecting()} 判定，这里只是兜住所有外部生成途径。
 */
@EventBusSubscriber(modid = Deathwhisper.MODID)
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

        // 通关后亡灵领域仍保留并补充小怪（含刷怪蛋/结构途径），仅封锁 Boss
        boolean trashMob = entity instanceof UndeadPuppet
                || entity instanceof WraithArcher
                || entity instanceof BlackguardTitan
                || entity instanceof SkeletalPterosaur;
        if (trashMob && level.dimension().equals(RealmDimensions.UNDEAD_REALM)) {
            return;
        }

        event.setSpawnCancelled(true);
    }
}
