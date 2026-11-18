package com.lrpe.magiccloak.client.renderer;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.client.ModModelLayers;
import com.lrpe.magiccloak.client.model.WraithArcherModel;
import com.lrpe.magiccloak.undead.WraithArcher;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * 游魂射手渲染器：绑定 {@link WraithArcherModel} 与独立纹理。
 */
public class WraithArcherRenderer extends HumanoidMobRenderer<WraithArcher, WraithArcherModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            MagicCloak.MODID, "textures/entity/wraith_archer.png");

    /** 上一 tick 的剩余蓄力值，用于按 partialTick 插值。 */
    private float lastCast = 0.0F;
    private int lastTickCount = -1;

    public WraithArcherRenderer(EntityRendererProvider.Context context) {
        super(context, new WraithArcherModel(context.bakeLayer(ModModelLayers.WRAITH_ARCHER)), 0.5F);
    }

    @Override
    public ResourceLocation getTextureLocation(WraithArcher entity) {
        return TEXTURE;
    }

    /**
     * 蓄力 tick 是每秒 20 次同步的整数，直接喂给模型抬手会一顿一顿。
     * 这里在 tick 边界存旧值，再按 partialTick 线性插值，得到每帧连续的进度。
     */
    @Override
    public void render(WraithArcher entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        if (entity.tickCount != this.lastTickCount) {
            this.lastCast = this.model.castTicks;
            this.lastTickCount = entity.tickCount;
        }
        float now = entity.getCastTicks();
        this.model.castTicks = this.lastCast + (now - this.lastCast) * partialTick;
        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    /**
     * 2 倍几何 + 0.5 缩放，需补偿原版固定平移不足造成的下沉。
     *
     * <p>脚底在 y=48，比标准人形的 24 多出一倍，需额外 0.75 格抬升；
     * 用 -0.75 的平移补足（-1.5 会过冲成悬空）。
     */
    @Override
    protected void scale(WraithArcher entity, PoseStack poseStack, float partialTickTime) {
        poseStack.scale(0.5F, 0.5F, 0.5F);
        poseStack.translate(0.0F, -0.75F, 0.0F);
    }
}
