package com.lrpe.magiccloak.client;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.registry.ModItems;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;

/**
 * 客户端颜色注册：为通用魔石 / 披风注册 {@link net.minecraft.client.color.item.ItemColor}。
 *
 * <p>{@link EventBusSubscriber} 默认挂在 mod 事件总线，{@link RegisterColorHandlersEvent.Item}
 * 是 mod 生命周期事件，因此无需显式指定总线。
 */
@EventBusSubscriber(modid = MagicCloak.MODID, value = Dist.CLIENT)
public class ClientColorSetup {
    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        event.register(
                new CloakItemColor(),
                ModItems.GENERIC_MAGIC_STONE.get(),
                ModItems.GENERIC_MAGIC_CLOAK.get()
        );
    }
}
