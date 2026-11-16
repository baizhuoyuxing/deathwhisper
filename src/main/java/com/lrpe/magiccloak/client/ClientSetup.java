package com.lrpe.magiccloak.client;

import com.lrpe.magiccloak.MagicCloak;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.resources.PlayerSkin;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.slf4j.Logger;
import com.mojang.logging.LogUtils;

/**
 * 客户端渲染注册：注册披风实体模型层，并把披风渲染层加到所有 LivingEntityRenderer。
 *
 * <p>EntityRenderersEvent 属于 IModBusEvent，{@link EventBusSubscriber} 会自动挂到 mod 总线，
 * 无需指定已废弃的 bus 参数。
 */
@EventBusSubscriber(modid = MagicCloak.MODID, value = Dist.CLIENT)
public final class ClientSetup {
    private static final Logger LOGGER = LogUtils.getLogger();

    private ClientSetup() {
    }

    /**
     * 注册披风穿戴模型的 LayerDefinition。
     */
    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(CloakWearModel.CLOAK_LAYER, CloakWearModel::createLayer);
    }

    /**
     * 遍历所有实体渲染器，对 LivingEntityRenderer 追加披风渲染层。
     *
     * <p>注意：玩家渲染器不在普通实体 map 中，而是单独存放在 skinMap 里，
     * 必须通过 getSkins()/getSkin() 单独处理，否则玩家自己不会显示披风。
     */
    @SubscribeEvent
    public static void addRenderLayers(EntityRenderersEvent.AddLayers event) {
        LOGGER.info("[ClientSetup] AddLayers fired skins={} entityTypes={}",
                event.getSkins(), event.getEntityTypes().size());
        // 1. 普通实体
        for (EntityType<?> type : event.getEntityTypes()) {
            EntityRenderer<?> renderer = event.getRenderer(type);
            if (renderer instanceof LivingEntityRenderer<?, ?> living) {
                addCloakLayer(living, event);
            }
        }
        // 2. 玩家（default 与 slim 两种皮肤模型）
        for (PlayerSkin.Model skin : event.getSkins()) {
            EntityRenderer<?> renderer = event.getSkin(skin);
            LOGGER.info("[ClientSetup] skin={} renderer={} isLiving={}",
                    skin, renderer, renderer instanceof LivingEntityRenderer);
            if (renderer instanceof LivingEntityRenderer<?, ?> living) {
                addCloakLayer(living, event);
            }
        }
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    private static void addCloakLayer(LivingEntityRenderer living, EntityRenderersEvent.AddLayers event) {
        living.addLayer(new CloakWearLayer(living, event.getEntityModels()));
    }
}
