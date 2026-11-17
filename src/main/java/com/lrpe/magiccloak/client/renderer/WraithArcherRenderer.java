package com.lrpe.magiccloak.client.renderer;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.client.ModModelLayers;
import com.lrpe.magiccloak.client.model.WraithArcherModel;
import com.lrpe.magiccloak.undead.WraithArcher;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * 游魂射手渲染器：绑定 {@link WraithArcherModel} 与独立纹理。
 */
public class WraithArcherRenderer extends HumanoidMobRenderer<WraithArcher, WraithArcherModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            MagicCloak.MODID, "textures/entity/wraith_archer.png");

    public WraithArcherRenderer(EntityRendererProvider.Context context) {
        super(context, new WraithArcherModel(context.bakeLayer(ModModelLayers.WRAITH_ARCHER)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(WraithArcher entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(WraithArcher entity, PoseStack poseStack, float partialTickTime) {
        poseStack.scale(0.5F, 0.5F, 0.5F);
    }
}
