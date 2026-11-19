package com.lrpe.magiccloak.client.renderer;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.client.ModModelLayers;
import com.lrpe.magiccloak.client.model.PuppetModel;
import com.lrpe.magiccloak.invasion.UndeadPuppet;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * 亡灵傀儡渲染器。
 *
 * <p>使用 Blockbench 里那张 64×64 的两层贴图，原样分成两趟渲染，不做任何融合：
 * 第一趟是主体 {@code undead_puppet.png}（继承自 HumanoidMobRenderer），
 * 第二趟是衣服层 {@code undead_puppet_clothes.png}，由一个附加的 RenderLayer 叠加。
 * 衣服层贴图在头部、手臂等区域本就是透明的，所以整模型重画一遍也不会糊住主体。
 */
public class PuppetRenderer extends HumanoidMobRenderer<UndeadPuppet, PuppetModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            MagicCloak.MODID, "textures/entity/undead_puppet.png");

    private static final ResourceLocation CLOTHES = ResourceLocation.fromNamespaceAndPath(
            MagicCloak.MODID, "textures/entity/undead_puppet_clothes.png");

    public PuppetRenderer(EntityRendererProvider.Context context) {
        super(context, new PuppetModel(context.bakeLayer(ModModelLayers.UNDEAD_PUPPET)), 0.5F);

        this.addLayer(new RenderLayer<UndeadPuppet, PuppetModel>(this) {
            @Override
            public ResourceLocation getTextureLocation(UndeadPuppet entity) {
                return CLOTHES;
            }

            @Override
            public void render(PoseStack poseStack, MultiBufferSource bufferSource, int packedLight,
                               UndeadPuppet entity, float limbSwing, float limbSwingAmount,
                               float partialTicks, float ageInTicks, float netHeadYaw, float headPitch) {
                VertexConsumer consumer = bufferSource.getBuffer(
                        RenderType.entityCutoutNoCull(CLOTHES));
                this.getParentModel().renderToBuffer(poseStack, consumer, packedLight,
                        OverlayTexture.NO_OVERLAY, 0xFFFFFFFF);
            }
        });
    }

    @Override
    public ResourceLocation getTextureLocation(UndeadPuppet entity) {
        return TEXTURE;
    }

    /**
     * 模型几何与 bbmodel 完全一致（总高 34 单位，脚底 24），与原版渲染管线的
     * {@code translate(0, -1.501, 0)} 天然对齐，所以这里不做任何缩放或位移。
     */
    @Override
    protected void scale(UndeadPuppet entity, PoseStack poseStack, float partialTickTime) {
        // bbmodel 1:1，无需变换。
    }
}
