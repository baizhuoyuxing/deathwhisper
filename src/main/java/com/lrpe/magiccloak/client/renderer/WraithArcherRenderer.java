package com.lrpe.magiccloak.client.renderer;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.client.ModModelLayers;
import com.lrpe.magiccloak.client.model.WraithArcherModel;
import com.lrpe.magiccloak.undead.WraithArcher;
import net.minecraft.util.Mth;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * 游魂射手渲染器：绑定按 Blockbench 模型转换的 {@link WraithArcherModel} 与独立纹理。
 * 标准 64x64 尺寸，无缩放、无额外位移，脚底正常贴地。
 */
public class WraithArcherRenderer extends HumanoidMobRenderer<WraithArcher, WraithArcherModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            MagicCloak.MODID, "textures/entity/wraith_archer.png");

    /** 上一 tick 的剩余蓄力值，用于按 partialTick 插值。 */
    private float prevCast = 0.0F;
    private float curCast = 0.0F;
    private int lastTickCount = Integer.MIN_VALUE;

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
     *
     * <p>锚点必须是「上一 tick 的原始剩余值」，不能回读模型上已经插过的结果，
     * 否则误差会一 tick 一 tick 累积，表现为手臂抖动。
     */
    @Override
    public void render(WraithArcher entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        int raw = entity.getCastTicks();
        if (entity.tickCount != this.lastTickCount) {
            this.lastTickCount = entity.tickCount;
            this.prevCast = this.curCast;
            this.curCast = raw;
        } else if (raw != this.curCast) {
            this.prevCast = this.curCast;
            this.curCast = raw;
        }

        // 剩余值递减时插值；重新起手（剩余值跳增）时直接取当前值，
        // 否则会在起手那一 tick 里插出一条「先满后空」的假动作
        this.model.castTicks = this.curCast >= this.prevCast
                ? this.curCast
                : Mth.lerp(partialTick, this.prevCast, this.curCast);

        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }
}
