package com.lrpe.deathwhisper.client.renderer;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.client.ModModelLayers;
import com.lrpe.deathwhisper.client.model.SkeletalPterosaurModel;
import com.lrpe.deathwhisper.undead.SkeletalPterosaur;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * 骸骨翼龙渲染器：绑定 128x128 的 {@code skeletal_pterosaur.png} 与
 * {@link SkeletalPterosaurModel}。模型 1 单位 = 1/16 格，翼展约 5.5 格，不额外缩放。
 *
 * <p>转弯与爬升不只是改朝向：这里把实体同步来的侧倾（压翼）与俯仰叠到模型上，
 * 让它像真的在空中拐弯、俯冲，而不是沿着一条直线平移。
 */
public class SkeletalPterosaurRenderer extends MobRenderer<SkeletalPterosaur, SkeletalPterosaurModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            Deathwhisper.MODID, "textures/entity/skeletal_pterosaur.png");

    public SkeletalPterosaurRenderer(EntityRendererProvider.Context context) {
        super(context, new SkeletalPterosaurModel(context.bakeLayer(ModModelLayers.SKELETAL_PTEROSAUR)), 0.7F);
    }

    @Override
    public void render(SkeletalPterosaur entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        // 啄击 tick 在服务端 20Hz 更新，这里按帧插值，避免攻击动作跳帧。
        this.model.renderStrikeProgress = entity.getStrikeProgress(partialTick);
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(SkeletalPterosaur entity) {
        return TEXTURE;
    }

    @Override
    protected void setupRotations(SkeletalPterosaur entity, PoseStack poseStack, float bob, float yRot,
                                  float partialTick, float scale) {
        super.setupRotations(entity, poseStack, bob, yRot, partialTick, scale);
        poseStack.mulPose(Axis.ZP.rotationDegrees(entity.getBankDeg()));
        poseStack.mulPose(Axis.XP.rotationDegrees(entity.getPitchDeg()));
    }
}
