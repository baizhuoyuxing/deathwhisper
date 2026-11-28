package com.lrpe.deathwhisper.client.renderer;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.client.ModModelLayers;
import com.lrpe.deathwhisper.client.model.WraithArcherModel;
import com.lrpe.deathwhisper.undead.WraithArcher;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;

/**
 * 游魂射手渲染器：256x256 wraith 贴图，原始几何高 50px（3.125 格），
 * 按 1.9 格碰撞箱缩放到 {@value #MODEL_SCALE}。
 *
 * <p>射击剩余 tick 是 20Hz 同步整数，这里在 tick 间按 partialTick 插值，
 * 再换算成 shoot 动画进度；死亡时跳过原版整体侧倒，由作者 death 关键帧接管。
 */
public class WraithArcherRenderer extends MobRenderer<WraithArcher, WraithArcherModel> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            Deathwhisper.MODID, "textures/entity/wraith_archer.png");

    /** 1.9 / 3.125 ≈ 0.608，取 0.6 让幽魂略低于碰撞箱上沿。 */
    private static final float MODEL_SCALE = 0.6F;

    /** 客户端预测的射击动画状态：按真实帧间隔推进，避免 20Hz metadata 造成停顿/跳帧。 */
    private boolean castActive;
    private float castElapsedSeconds;
    private long lastFrameNanos = System.nanoTime();

    public WraithArcherRenderer(EntityRendererProvider.Context context) {
        super(context, new WraithArcherModel(context.bakeLayer(ModModelLayers.WRAITH_ARCHER)), 0.5F);
    }

    @Override
    public void render(WraithArcher entity, float entityYaw, float partialTick,
                       PoseStack poseStack, MultiBufferSource buffer, int packedLight) {
        long nowNanos = System.nanoTime();
        float frameDelta = (nowNanos - this.lastFrameNanos) / 1_000_000_000.0F;
        this.lastFrameNanos = nowNanos;
        // 暂停/断点后的首帧不要一次推进几秒。
        frameDelta = Mth.clamp(frameDelta, 0.0F, 0.1F);

        boolean casting = entity.getCastTicks() > 0;
        if (casting) {
            if (!this.castActive) {
                this.castActive = true;
                this.castElapsedSeconds = 0.0F;
            }
            this.castElapsedSeconds += frameDelta;
        } else {
            this.castActive = false;
            this.castElapsedSeconds = 0.0F;
        }

        float shootLengthSeconds = WraithArcher.CAST_DURATION / 20.0F;
        this.model.shootProgress = casting
                ? Mth.clamp(this.castElapsedSeconds / shootLengthSeconds, 0.0F, 1.0F)
                : 0.0F;
        this.model.deathProgress = entity.deathTime > 0
                ? Mth.clamp((entity.deathTime + partialTick) / 20.0F, 0.0F, 1.0F)
                : 0.0F;

        super.render(entity, entityYaw, partialTick, poseStack, buffer, packedLight);
    }

    @Override
    protected void setupRotations(WraithArcher entity, PoseStack poseStack, float bob, float yRot,
                                  float partialTick, float scale) {
        if (entity.deathTime <= 0) {
            super.setupRotations(entity, poseStack, bob, yRot, partialTick, scale);
            return;
        }
        // 作者 death 片段自带下沉/倾倒，避免再叠加原版死亡侧倒。
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - entity.getYRot()));
    }

    @Override
    protected void scale(WraithArcher entity, PoseStack poseStack, float partialTickTime) {
        poseStack.scale(MODEL_SCALE, MODEL_SCALE, MODEL_SCALE);
    }

    @Override
    public ResourceLocation getTextureLocation(WraithArcher entity) {
        return TEXTURE;
    }
}
