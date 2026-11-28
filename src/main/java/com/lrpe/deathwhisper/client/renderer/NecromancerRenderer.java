package com.lrpe.deathwhisper.client.renderer;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.client.ModModelLayers;
import com.lrpe.deathwhisper.client.model.NecromancerModel;
import com.lrpe.deathwhisper.undead.Necromancer;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * 亡灵法师渲染器：绑定 {@link NecromancerModel}（lich）与独立纹理。
 *
 * <p>lich 几何高 106 unit（约 6.6 格），碰撞箱为 1.0×3.6，因此整体缩放到 0.543，
 * 使可见高度约 3.6 格与碰撞箱对齐；每帧把归一化施法进度写进模型。
 */
public class NecromancerRenderer extends MobRenderer<Necromancer, NecromancerModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            Deathwhisper.MODID, "textures/entity/necromancer.png");

    /** 106 unit × 0.543 / 16 ≈ 3.6 格，与碰撞箱对齐。 */
    private static final float MODEL_SCALE = 0.543F;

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
