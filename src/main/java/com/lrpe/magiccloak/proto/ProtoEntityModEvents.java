package com.lrpe.magiccloak.proto;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.invasion.UndeadPuppet;
import com.lrpe.magiccloak.undead.BlackguardTitan;
import com.lrpe.magiccloak.undead.Necromancer;
import com.lrpe.magiccloak.undead.WraithArcher;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

/**
 * 实体默认属性注册：阶段 0 免疫 Boss，以及阶段 2 亡灵傀儡。
 *
 * <p>{@link EntityAttributeCreationEvent} 实现 IModBusEvent，
 * 自动订阅器会据事件类型自动路由到 Mod 总线，无需显式指定 bus。
 */
@EventBusSubscriber(modid = MagicCloak.MODID)
public class ProtoEntityModEvents {
    @SubscribeEvent
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ProtoEntities.IMMUNE_BOSS.get(), ImmuneBossProto.createAttributes().build());
        event.put(ProtoEntities.UNDEAD_PUPPET.get(), UndeadPuppet.createAttributes().build());
        event.put(ProtoEntities.WRAITH_ARCHER.get(), WraithArcher.createAttributes().build());
        event.put(ProtoEntities.BLACKGUARD_TITAN.get(), BlackguardTitan.createAttributes().build());
        event.put(ProtoEntities.NECROMANCER.get(), Necromancer.createAttributes().build());
    }
}
