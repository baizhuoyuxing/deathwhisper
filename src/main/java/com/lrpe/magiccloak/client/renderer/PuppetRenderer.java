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
     * <p>模型脚底在 y=48（标准人形 24 的 2 倍），原版 {@code LivingEntityRenderer}
     * 在调用本方法后还会执行硬编码的 {@code translate(0,-1.501,0)}；这个平移同样会被
     * {@code scale(0.5)} 折半，只剩 0.75 格，于是整只模型下沉 0.75 格、双腿埋进地面。
     * 这里补一笔 -1.5 的平移（经 0.5 缩放后为 +0.75 格）把脚底顶回方块表面。
     */
    @Override
    protected void scale(UndeadPuppet entity, PoseStack poseStack, float partialTickTime) {
        poseStack.scale(0.5F, 0.5F, 0.5F);
        poseStack.translate(0.0F, -1.5F, 0.0F);
    }
}
