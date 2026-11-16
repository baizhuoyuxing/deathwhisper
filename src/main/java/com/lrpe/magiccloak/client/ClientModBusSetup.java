package com.lrpe.magiccloak.client;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.registry.ModBlockEntities;
import com.lrpe.magiccloak.registry.ModMenuTypes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/**
 * 灌注台客户端注册：容器屏幕与方块实体液面渲染器。
 */
@EventBusSubscriber(modid = MagicCloak.MODID, value = Dist.CLIENT)
public final class ClientModBusSetup {

    private ClientModBusSetup() {
    }

    @SubscribeEvent
    public static void registerMenuScreens(RegisterMenuScreensEvent event) {
        event.register(ModMenuTypes.INFUSER.get(), InfuserScreen::new);
    }

    @SubscribeEvent
    public static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(
                ModBlockEntities.INFUSER.get(), InfuserBlockEntityRenderer::new);
    }
}
