package com.lrpe.deathwhisper.proto;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.invasion.UndeadPuppet;
import com.lrpe.deathwhisper.undead.BlackguardTitan;
import com.lrpe.deathwhisper.undead.Necromancer;
import com.lrpe.deathwhisper.undead.SkeletalPterosaur;
import com.lrpe.deathwhisper.undead.WraithArcher;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

/**
 * 实体默认属性注册：亡灵生物与 Boss。
 *
 * <p>{@link EntityAttributeCreationEvent} 实现 IModBusEvent，
 * 自动订阅器会据事件类型自动路由到 Mod 总线，无需显式指定 bus。
 */
@EventBusSubscriber(modid = Deathwhisper.MODID)
public class ProtoEntityModEvents {
    @SubscribeEvent
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ProtoEntities.UNDEAD_PUPPET.get(), UndeadPuppet.createAttributes().build());
        event.put(ProtoEntities.WRAITH_ARCHER.get(), WraithArcher.createAttributes().build());
        event.put(ProtoEntities.SKELETAL_PTEROSAUR.get(), SkeletalPterosaur.createAttributes().build());
        event.put(ProtoEntities.BLACKGUARD_TITAN.get(), BlackguardTitan.createAttributes().build());
        event.put(ProtoEntities.NECROMANCER.get(), Necromancer.createAttributes().build());
    }
}


