package com.lrpe.magiccloak.proto;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.invasion.RealmPortalRenderer;
import com.lrpe.magiccloak.invasion.SoulPortalRenderer;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * 阶段 0 风险4：仅客户端，为免疫 Boss 绑定原版僵尸渲染器，无需自定义模型/纹理。
 *
 * <p>{@link EntityRenderersEvent} 实现 IModBusEvent，自动路由到 Mod 总线；
 * value=Dist.CLIENT 保证该类仅在客户端加载，避免服务端引用客户端渲染类。
 */
@EventBusSubscriber(modid = MagicCloak.MODID, value = Dist.CLIENT)
public class ClientEntityEvents {
    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ProtoEntities.IMMUNE_BOSS.get(), ZombieRenderer::new);
        event.registerEntityRenderer(ProtoEntities.UNDEAD_PUPPET.get(), ZombieRenderer::new);
        event.registerEntityRenderer(ProtoEntities.SOUL_PORTAL.get(), SoulPortalRenderer::new);
        event.registerEntityRenderer(ProtoEntities.REALM_PORTAL.get(), RealmPortalRenderer::new);
    }
}
