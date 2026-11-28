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
import org.joml.Quaternionf;

/**
 * 入侵主传送门 {@link RealmPortalEntity} 的客户端渲染器，分两层绘制（均面向相机）：
 * <ol>
 *   <li>框架层（骷髅头 + 上下颚 + 两只手）：固定不旋转。</li>
 *   <li>漩涡层（青色能量漩涡 + 黑色中心）：绕中心持续旋转。</li>
 * </ol>
 *
 * <p>实际能否进入由 {@link RealmPortalEntity} 中固定朝向、沿 x 横向展开的薄门平面
 * 判定，与视觉朝向、旋转无关。
 */
public class RealmPortalRenderer extends EntityRenderer<RealmPortalEntity> {

    private static final ResourceLocation FRAME_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("deathwhisper", "textures/entity/soul_portal_frame.png");
    private static final ResourceLocation SWIRL_TEXTURE =
            ResourceLocation.fromNamespaceAndPath("deathwhisper", "textures/entity/soul_portal_swirl.png");

    /** 门体宽/高缩放（4×4）。 */
    private static final float WIDTH_SCALE = 4.0F;
    private static final float HEIGHT_SCALE = 4.0F;

    public RealmPortalRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public void render(RealmPortalEntity entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource bufferSource, int packedLight) {
        // 结局收束时门体逐渐放大、漩涡转得更快
        float collapse = entity.collapseProgress();
        float grow = 1.0F + collapse * (RealmPortalEntity.COLLAPSE_MAX_SCALE - 1.0F);
        float angle = (entity.tickCount + partialTick) * (0.12F + collapse * 0.18F);

        // 漩涡层（先画，位于骷髅嘴内部深处）：面向相机、绕中心持续旋转
        poseStack.pushPose();
        poseStack.translate(0.0F, 2.0F, 0.0F);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        poseStack.scale(WIDTH_SCALE * grow, HEIGHT_SCALE * grow, WIDTH_SCALE * grow);
        poseStack.mulPose(new Quaternionf().rotationZ(angle));
        VertexConsumer swirlConsumer =
                bufferSource.getBuffer(RenderType.entityTranslucentEmissive(SWIRL_TEXTURE));
        quad(swirlConsumer, poseStack.last());
        poseStack.popPose();

        // 框架层（后画，位于前景）：面向相机、不旋转。其不透明的骷髅头/手/颚
        // 盖住漩涡边缘，中央透明的嘴部区域露出内部漩涡。
        poseStack.pushPose();
        poseStack.translate(0.0F, 2.0F, 0.0F);
        poseStack.mulPose(this.entityRenderDispatcher.cameraOrientation());
        poseStack.scale(WIDTH_SCALE * grow, HEIGHT_SCALE * grow, WIDTH_SCALE * grow);
        VertexConsumer frameConsumer =
                bufferSource.getBuffer(RenderType.entityTranslucentEmissive(FRAME_TEXTURE));
        quad(frameConsumer, poseStack.last());
        poseStack.popPose();

        super.render(entity, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    /** 构建一个面向相机的四边形（位于局部 XY 平面，法线 ±z）。 */
    private static void quad(VertexConsumer consumer, PoseStack.Pose pose) {
        consumer.addVertex(pose, -0.5F, -0.5F, 0.0F)
                .setColor(255, 255, 255, 255)
                .setUv(0.0F, 1.0F)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, 0.0F, 0.0F, 1.0F);
        consumer.addVertex(pose, 0.5F, -0.5F, 0.0F)
                .setColor(255, 255, 255, 255)
                .setUv(1.0F, 1.0F)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, 0.0F, 0.0F, 1.0F);
        consumer.addVertex(pose, 0.5F, 0.5F, 0.0F)
                .setColor(255, 255, 255, 255)
                .setUv(1.0F, 0.0F)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, 0.0F, 0.0F, 1.0F);
        consumer.addVertex(pose, -0.5F, 0.5F, 0.0F)
                .setColor(255, 255, 255, 255)
                .setUv(0.0F, 0.0F)
                .setOverlay(OverlayTexture.NO_OVERLAY)
                .setLight(LightTexture.FULL_BRIGHT)
                .setNormal(pose, 0.0F, 0.0F, 1.0F);
    }

    @Override
    public ResourceLocation getTextureLocation(RealmPortalEntity entity) {
        return FRAME_TEXTURE;
    }
}
