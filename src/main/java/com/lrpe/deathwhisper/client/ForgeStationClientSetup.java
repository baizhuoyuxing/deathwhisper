package com.lrpe.deathwhisper.client;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.forge.registry.ForgeStationMenuTypes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

/**
 * 客户端注册：把铸剑工艺站菜单绑定到屏幕。
 */
@EventBusSubscriber(modid = Deathwhisper.MODID, value = Dist.CLIENT, bus = EventBusSubscriber.Bus.MOD)
public class ForgeStationClientSetup {
    @SubscribeEvent
    public static void registerScreens(RegisterMenuScreensEvent event) {
        event.register(ForgeStationMenuTypes.FORGE_STATION.get(), ForgeStationScreen::new);
    }
}
