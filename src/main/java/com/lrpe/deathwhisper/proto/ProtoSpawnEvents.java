package com.lrpe.deathwhisper.proto;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.realm.RealmDimensions;
import net.minecraft.world.entity.EntityType;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.FinalizeSpawnEvent;

/**
 * 维度刷怪限制：亡灵领域只允许本模组怪物刷新。
 *
 * <p>监听 {@link FinalizeSpawnEvent}（游戏总线，仅服务端，在 Mob.finalizeSpawn 前触发）：
 * 当刷新发生在亡灵领域维度，且实体类型的注册命名空间不是本模组时，
 * 调用 {@link FinalizeSpawnEvent#setSpawnCancelled} 直接阻止该实体生成；
 * 本模组实体（命名空间为 deathwhisper）一律放行。
 *
 * <p>用命名空间判断而非具体类，可在后续新增任意模组怪物时自动放行，无需改动本事件。
 */
@EventBusSubscriber(modid = Deathwhisper.MODID)
public class ProtoSpawnEvents {
    @SubscribeEvent
    public static void onFinalizeSpawn(FinalizeSpawnEvent event) {
        // 仅在亡灵领域维度生效，其他维度维持原版刷新
        if (!event.getLevel().getLevel().dimension().equals(RealmDimensions.UNDEAD_REALM)) {
            return;
        }

        String namespace = EntityType.getKey(event.getEntity().getType()).getNamespace();
        if (!Deathwhisper.MODID.equals(namespace)) {
            event.setSpawnCancelled(true);
        }
    }
}

