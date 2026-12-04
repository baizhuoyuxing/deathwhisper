package com.lrpe.deathwhisper.client.renderer;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.client.ModModelLayers;
import com.lrpe.deathwhisper.client.model.BlackguardTitanModel;
import com.lrpe.deathwhisper.undead.BlackguardTitan;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * 黑铠殓骸渲染器（黑骷髅模型）：绑定 {@link BlackguardTitanModel} 与 256x256 贴图。
 *
 * <p>模型 48 unit（3 格），碰撞箱 1.2×2.7，整体缩放 {@value #MODEL_SCALE}，
 * 让可见高度约 2.7 格与碰撞箱对齐。每帧把攻击进度和死亡进度写进模型。
 */
public class BlackguardTitanRenderer extends MobRenderer<BlackguardTitan, BlackguardTitanModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            Deathwhisper.MODID, "textures/entity/darkbone.png");

    /** 2.7 / 3：48 unit × 0.9 / 16 = 2.7 格，与碰撞箱对齐。 */
    private static final float MODEL_SCALE = 0.9F;

    public BlackguardTitanRenderer(EntityRendererProvider.Context context) {
        super(context, new BlackguardTitanModel(context.bakeLayer(ModModelLayers.BLACKGUARD_TITAN)), 0.9F);
    }

    @Override
    public ResourceLocation getTextureLocation(BlackguardTitan entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(BlackguardTitan entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE);
    }

    @Override
    public void render(BlackguardTitan entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        this.model.swingProgress = entity.getAttackAnim(partialTick);
        this.model.deathProgress = entity.deathTime > 0
                ? Mth.clamp((entity.deathTime + partialTick) / 20.0F, 0.0F, 1.0F)
                : 0.0F;
        // 架盾进度按 tick 同步，这里补上 partialTick，渲染帧间才不会一格一格跳。
        // 0~6 秒只播到 1.3 秒（压盾姿态）并停住，第 7 秒那 1.3 秒才是起跳反击段。
        int counterProgress = entity.getCounterProgress();
        float counterSeconds = 0.0F;
        if (counterProgress > 0) {
            if (counterProgress <= BlackguardTitan.COUNTER_GUARD_TICKS) {
                counterSeconds = Math.min((counterProgress + partialTick) / 20.0F,
                        BlackguardTitan.COUNTER_GUARD_HOLD);
            } else {
                counterSeconds = BlackguardTitan.COUNTER_GUARD_HOLD
                        + (counterProgress - BlackguardTitan.COUNTER_GUARD_TICKS + partialTick) / 20.0F;
            }
        }
        this.model.counterSeconds = counterSeconds;
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    protected void setupRotations(BlackguardTitan entity, PoseStack poseStack, float bob, float yRot,
                                  float partialTick, float scale) {
        if (entity.deathTime <= 0) {
            super.setupRotations(entity, poseStack, bob, yRot, partialTick, scale);
            return;
        }
        // 作者 death 片段自带下沉/倒地，跳过原版整体侧倒。
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entity.getYRot()));
    }
}
