package com.lrpe.deathwhisper.client.renderer;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.client.ModModelLayers;
import com.lrpe.deathwhisper.client.model.PuppetModel;
import com.lrpe.deathwhisper.invasion.UndeadPuppet;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * 亡灵傀儡渲染器。
 *
 * <p>新模型为 256×256 单张贴图，原始几何高 84px（5.25 格）。当前实体碰撞箱仍是
 * {@code 0.6×1.95}，因此整体缩放 {@value #MODEL_SCALE}，让视觉高度约为 1.95 格，
 * 脚底仍对齐实体原点。攻击进度每帧写入模型，避免 attackAnim 只有 20Hz 的卡顿。
 */
public class PuppetRenderer extends MobRenderer<UndeadPuppet, PuppetModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            Deathwhisper.MODID, "textures/entity/undead_puppet.png");

    /** 1.95 / 5.25：把 84px 高的源模型缩到现有碰撞箱高度。 */
    private static final float MODEL_SCALE = 0.3714F;

    public PuppetRenderer(EntityRendererProvider.Context context) {
        super(context, new PuppetModel(context.bakeLayer(ModModelLayers.UNDEAD_PUPPET)), 0.45F);
    }

    @Override
    public void render(UndeadPuppet entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        this.model.swingProgress = entity.getAttackAnim(partialTick);
        this.model.deathProgress = entity.deathTime > 0
                ? Mth.clamp((entity.deathTime + partialTick) / 20.0F, 0.0F, 1.0F)
                : 0.0F;
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    protected void setupRotations(UndeadPuppet entity, PoseStack poseStack, float bob, float yRot,
                                  float partialTick, float scale) {
        if (entity.deathTime <= 0) {
            super.setupRotations(entity, poseStack, bob, yRot, partialTick, scale);
            return;
        }
        // 作者 death 关键帧已经包含身体下沉/倒下；跳过原版整体侧倒，避免双重死亡旋转。
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entity.getYRot()));
    }

    @Override
    public ResourceLocation getTextureLocation(UndeadPuppet entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(UndeadPuppet entity, PoseStack poseStack, float partialTickTime) {
        poseStack.scale(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE);
    }
}
