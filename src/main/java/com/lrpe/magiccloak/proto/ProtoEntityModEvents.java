package com.lrpe.magiccloak.proto;

import com.lrpe.magiccloak.MagicCloak;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;

/**
 * 阶段 0 风险4：为免疫 Boss 注册默认属性（复用僵尸属性）。
 *
 * <p>{@link EntityAttributeCreationEvent} 实现 IModBusEvent，
 * 自动订阅器会据事件类型自动路由到 Mod 总线，无需显式指定 bus。
 */
@EventBusSubscriber(modid = MagicCloak.MODID)
public class ProtoEntityModEvents {
    @SubscribeEvent
    public static void registerAttributes(EntityAttributeCreationEvent event) {
        event.put(ProtoEntities.IMMUNE_BOSS.get(), ImmuneBossProto.createAttributes().build());
    }
}
