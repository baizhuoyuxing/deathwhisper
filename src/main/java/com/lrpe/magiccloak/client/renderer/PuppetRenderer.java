package com.lrpe.magiccloak.client.renderer;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.client.ModModelLayers;
import com.lrpe.magiccloak.client.model.PuppetModel;
import com.lrpe.magiccloak.invasion.UndeadPuppet;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * 亡灵傀儡渲染器：绑定 {@link PuppetModel} 与独立纹理。
 */
public class PuppetRenderer extends HumanoidMobRenderer<UndeadPuppet, PuppetModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            MagicCloak.MODID, "textures/entity/undead_puppet.png");

    public PuppetRenderer(EntityRendererProvider.Context context) {
        super(context, new PuppetModel(context.bakeLayer(ModModelLayers.UNDEAD_PUPPET)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(UndeadPuppet entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(UndeadPuppet entity, PoseStack poseStack, float partialTickTime) {
        poseStack.scale(0.5F, 0.5F, 0.5F);
    }
}
