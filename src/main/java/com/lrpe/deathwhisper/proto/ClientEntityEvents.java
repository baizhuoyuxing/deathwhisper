package com.lrpe.deathwhisper.proto;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.client.ModModelLayers;
import com.lrpe.deathwhisper.client.model.BlackguardTitanModel;
import com.lrpe.deathwhisper.client.model.NecromancerModel;
import com.lrpe.deathwhisper.client.model.PuppetModel;
import com.lrpe.deathwhisper.client.model.SkeletalPterosaurModel;
import com.lrpe.deathwhisper.client.model.SoulShardModel;
import com.lrpe.deathwhisper.client.model.WraithArcherModel;
import com.lrpe.deathwhisper.client.renderer.BlackguardTitanRenderer;
import com.lrpe.deathwhisper.client.renderer.NecromancerRenderer;
import com.lrpe.deathwhisper.client.renderer.PuppetRenderer;
import com.lrpe.deathwhisper.client.renderer.SoulFireArrowRenderer;
import com.lrpe.deathwhisper.client.renderer.SkeletalPterosaurRenderer;
import com.lrpe.deathwhisper.client.renderer.SoulShardRenderer;
import com.lrpe.deathwhisper.client.renderer.WraithArcherRenderer;
import com.lrpe.deathwhisper.invasion.RealmPortalRenderer;
import com.lrpe.deathwhisper.invasion.SoulPortalRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * 仅客户端：注册自定义实体模型层与渲染器。
 *
 * <p>{@link EntityRenderersEvent} 自动路由到 Mod 总线；value=Dist.CLIENT 保证该类
 * 仅在客户端加载，避免服务端引用客户端渲染类。免疫 Boss 仍沿用原版僵尸渲染器。
 */
@EventBusSubscriber(modid = Deathwhisper.MODID, value = Dist.CLIENT)
public class ClientEntityEvents {

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ModModelLayers.UNDEAD_PUPPET, PuppetModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.WRAITH_ARCHER, WraithArcherModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.BLACKGUARD_TITAN, BlackguardTitanModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.NECROMANCER, NecromancerModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.SKELETAL_PTEROSAUR, SkeletalPterosaurModel::createBodyLayer);
        event.registerLayerDefinition(ModModelLayers.SOUL_SHARD, SoulShardModel::createBodyLayer);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ProtoEntities.UNDEAD_PUPPET.get(), PuppetRenderer::new);
        event.registerEntityRenderer(ProtoEntities.WRAITH_ARCHER.get(), WraithArcherRenderer::new);
        event.registerEntityRenderer(ProtoEntities.BLACKGUARD_TITAN.get(), BlackguardTitanRenderer::new);
        event.registerEntityRenderer(ProtoEntities.NECROMANCER.get(), NecromancerRenderer::new);
        event.registerEntityRenderer(ProtoEntities.SKELETAL_PTEROSAUR.get(), SkeletalPterosaurRenderer::new);
        event.registerEntityRenderer(ProtoEntities.SOUL_SHARD.get(), SoulShardRenderer::new);
        event.registerEntityRenderer(ProtoEntities.SOUL_FIRE_ARROW.get(), SoulFireArrowRenderer::new);
        event.registerEntityRenderer(ProtoEntities.SOUL_PORTAL.get(), SoulPortalRenderer::new);
        event.registerEntityRenderer(ProtoEntities.REALM_PORTAL.get(), RealmPortalRenderer::new);
    }
}



