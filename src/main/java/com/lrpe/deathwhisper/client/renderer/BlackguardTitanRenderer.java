package com.lrpe.deathwhisper.client.renderer;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.client.ModModelLayers;
import com.lrpe.deathwhisper.client.model.BlackguardTitanModel;
import com.lrpe.deathwhisper.undead.BlackguardTitan;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * 黑铠殓骸渲染器：绑定 {@link BlackguardTitanModel}（skeleton）与独立纹理，阴影更宽。
 *
 * <p>skeleton 几何高 72 unit（约 4.5 格），碰撞箱 1.2×2.7，整体缩放 0.6，
 * 使可见高度约 2.7 格与碰撞箱对齐。每帧把
 * {@code entity.getAttackAnim(partialTick)} 的平滑值写进模型。
 */
public class BlackguardTitanRenderer extends MobRenderer<BlackguardTitan, BlackguardTitanModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            Deathwhisper.MODID, "textures/entity/blackguard_titan.png");

    /** 72 unit × 0.6 / 16 = 2.7 格，与碰撞箱对齐。 */
    private static final float MODEL_SCALE = 0.6F;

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
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }
}
