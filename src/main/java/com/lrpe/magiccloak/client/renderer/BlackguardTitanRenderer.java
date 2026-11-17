package com.lrpe.magiccloak.client.renderer;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.client.ModModelLayers;
import com.lrpe.magiccloak.client.model.BlackguardTitanModel;
import com.lrpe.magiccloak.undead.BlackguardTitan;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * 黑铠殓骸渲染器：绑定 {@link BlackguardTitanModel} 与独立纹理，阴影更宽。
 */
public class BlackguardTitanRenderer extends MobRenderer<BlackguardTitan, BlackguardTitanModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            MagicCloak.MODID, "textures/entity/blackguard_titan.png");

    public BlackguardTitanRenderer(EntityRendererProvider.Context context) {
        super(context, new BlackguardTitanModel(context.bakeLayer(ModModelLayers.BLACKGUARD_TITAN)), 0.9F);
    }

    @Override
    public ResourceLocation getTextureLocation(BlackguardTitan entity) {
        return TEXTURE;
    }
}
