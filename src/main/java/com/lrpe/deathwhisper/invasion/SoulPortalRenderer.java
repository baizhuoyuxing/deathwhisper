package com.lrpe.deathwhisper.invasion;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

/**
 * 客户端渲染器：把 {@link SoulPortalEntity} 渲染成一个面向相机、持续旋转、
 * 带淡入/淡出缩放的半透明自发光能量漩涡，外层粒子由实体在服务端驱动。
 */
public class SoulPortalRenderer extends EntityRenderer<SoulPortalEntity> {

    private static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath("deathwhisper", "textures/entity/soul_portal.png");

    /** 满状态时能量体的基础格大小（四边形原始为 1 格），让传送门更醒目。 */
    private static final float BASE_SIZE = 1.0F;

    public SoulPortalRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(SoulPortalEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        float life = (entity.tickCount + partialTick) / entity.getLifetime();
        life = Mth.clamp(life, 0.0F, 1.0F);

        // 缩放：仅在最初 8% 快速淡入、最后 8% 快速淡出，中间绝大部分时间保持满状态
        float scale;
        if (life < 0.08F) {
            scale = Mth.map(life, 0.0F, 0.08F, 0.1F, 1.0F);
        } else if (life > 0.92F) {
            scale = Mth.map(life, 0.92F, 1.0F, 1.0F, 0.3F);
        } else {
            scale = 1.0F;
        }
        // 仅在最后 8% 降低顶点 alpha，其余时间完全不透明
        float alpha = life > 0.92F ? Mth.map(life, 0.92F, 1.0F, 1.0F, 0.0F) : 1.0F;

        // 平面内持续旋转
        float angle = (entity.tickCount + partialTick) * 0.18F;

        poseStack.pushPose();
        poseStack.translate(0.0F, 0.55F, 0.0F);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        poseStack.scale(scale * BASE_SIZE, scale * BASE_SIZE, scale * BASE_SIZE);
        poseStack.mulPose(new Quaternionf().rotationZ(angle));

        VertexConsumer consumer =
                bufferSource.getBuffer(RenderType.entityTranslucentEmissive(TEXTURE));
        PoseStack.Pose pose = poseStack.last();
        int a = (int) (255 * alpha);
        quad(consumer, pose, a);

        poseStack.popPose();
        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    /** 构建一个面向相机的四边形。 */
    private static void quad(VertexConsumer consumer, PoseStack.Pose pose, int alpha) {
        consumer.addVertex(pose, -0.5F, -0.5F, 0.0F)
                .setColor(255, 255, 255, alpha)
                .setUv(0.0F, 1.0F)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, 0.0F, 0.0F, 1.0F);
        consumer.addVertex(pose, 0.5F, -0.5F, 0.0F)
                .setColor(255, 255, 255, alpha)
                .setUv(1.0F, 1.0F)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, 0.0F, 0.0F, 1.0F);
        consumer.addVertex(pose, 0.5F, 0.5F, 0.0F)
                .setColor(255, 255, 255, alpha)
                .setUv(1.0F, 0.0F)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, 0.0F, 0.0F, 1.0F);
        consumer.addVertex(pose, -0.5F, 0.5F, 0.0F)
                .setColor(255, 255, 255, alpha)
                .setUv(0.0F, 0.0F)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, 0.0F, 0.0F, 1.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(SoulPortalEntity entity) {
        return TEXTURE;
    }
}
