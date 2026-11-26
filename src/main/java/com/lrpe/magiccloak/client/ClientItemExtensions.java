package com.lrpe.magiccloak.client;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.client.renderer.BulwarkShieldBEWLR;
import com.lrpe.magiccloak.proto.ProtoItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

/** 客户端物品扩展：给殓骸黑盾注册原版盾牌 BEWLR。 */
@EventBusSubscriber(modid = MagicCloak.MODID, value = Dist.CLIENT)
public class ClientItemExtensions {

    private static BulwarkShieldBEWLR shieldRenderer;

    @SubscribeEvent
    public static void register(RegisterClientExtensionsEvent event) {
        event.registerItem(new IClientItemExtensions() {
            @Override
            public BlockEntityWithoutLevelRenderer getCustomRenderer() {
                if (shieldRenderer == null) {
                    Minecraft mc = Minecraft.getInstance();
                    shieldRenderer = new BulwarkShieldBEWLR(
                            mc.getBlockEntityRenderDispatcher(), mc.getEntityModels());
                }
                return shieldRenderer;
            }
        }, ProtoItems.BLACKGUARD_BULWARK.get());
    }
}
