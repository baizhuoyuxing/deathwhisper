package com.lrpe.deathwhisper.undead;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.realm.RealmDimensions;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

/**
 * 首领生成守卫：亡灵法师只允许出现在亡灵领域（死寂荒原）。
 *
 * <p>覆盖所有生成途径（自然生成、刷怪蛋、结构放置、指令外的方块生成），
 * 一旦目标维度不是 {@link RealmDimensions#UNDEAD_REALM} 就取消这次生成，
 * 避免首领被刷怪蛋或其它模组带到主世界。
 */
@EventBusSubscriber(modid = Deathwhisper.MODID)
public final class BossSpawnGuard {

    private BossSpawnGuard() {
    }

    @SubscribeEvent
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        if (!(event.getEntity() instanceof Necromancer)) {
            return;
        }
        if (event.getLevel().getLevel().dimension().equals(RealmDimensions.UNDEAD_REALM)) {
            return;
        }
        event.setSpawnCancelled(true);
    }
}


