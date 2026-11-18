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

    /**
     * 2 倍几何 + 0.5 缩放。
     *
     * <p>模型脚底在 y=48（标准人形 24 的两倍）。原版 {@code LivingEntityRenderer} 在
     * 本方法之后还会执行硬编码的 {@code translate(0,-1.501,0)}，它只够抵消 24px 的脚底；
     * 几何翻倍后脚底在 48px，等效需要 1.5 格抬升，缺 0.75 格，模型整体沉入地面。
     * 这里补一笔 -0.75 的平移把脚底顶回方块表面（-1.5 会过冲成悬空）。
     */
    @Override
    protected void scale(UndeadPuppet entity, PoseStack poseStack, float partialTickTime) {
        poseStack.scale(0.5F, 0.5F, 0.5F);
        poseStack.translate(0.0F, -0.75F, 0.0F);
    }
}
