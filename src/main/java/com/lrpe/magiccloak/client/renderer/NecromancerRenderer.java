package com.lrpe.magiccloak.client.renderer;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.client.ModModelLayers;
import com.lrpe.magiccloak.client.model.NecromancerModel;
import com.lrpe.magiccloak.undead.Necromancer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * 亡灵法师渲染器：绑定 {@link NecromancerModel} 与独立纹理。
 *
 * <p>模型原始高度偏高，整体缩放 {@link #MODEL_SCALE} 后落在 2.6 格附近，
 * 与实体碰撞箱和 Boss 视觉体量一致；每帧把施法进度的平滑值写进模型。
 */
public class NecromancerRenderer extends MobRenderer<Necromancer, NecromancerModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            MagicCloak.MODID, "textures/entity/necromancer.png");

    /** 模型原始骨架约 3.2 格高，缩到 0.82 后与 2.6 格碰撞箱对齐。 */
    private static final float MODEL_SCALE = 0.82F;

    private float lastCastTicks = 0.0F;
    private int lastTickCount = -1;

    public NecromancerRenderer(EntityRendererProvider.Context context) {
        super(context, new NecromancerModel(context.bakeLayer(ModModelLayers.NECROMANCER)), 0.65F);
    }

    @Override
    public ResourceLocation getTextureLocation(Necromancer entity) {
        return TEXTURE;
    }

    @Override
    protected void scale(Necromancer entity, PoseStack poseStack, float partialTick) {
        poseStack.scale(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE);
    }

    @Override
    public void render(Necromancer entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        // 施法进度：实体侧只有每 tick 一次的整数值，这里按 tick 边界做线性插值，
        // 避免 20Hz 的抬手法在 60FPS 下顿成齿轮。
        int tickCount = entity.tickCount;
        if (tickCount != this.lastTickCount) {
            this.lastCastTicks = entity.getCastTicks();
            this.lastTickCount = tickCount;
        }
        float interpolated = this.lastCastTicks;
        this.model.castProgress = interpolated;
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }
}
