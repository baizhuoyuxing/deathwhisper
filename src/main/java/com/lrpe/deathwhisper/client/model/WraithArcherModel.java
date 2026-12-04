package com.lrpe.deathwhisper.client.model;

import com.lrpe.deathwhisper.client.model.bedrock.BedrockAnimModel;
import com.lrpe.deathwhisper.client.model.bedrock.BedrockGeoLoader;
import com.lrpe.deathwhisper.undead.WraithArcher;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/**
 * 游魂射手（幽魂射手）模型：几何来自 `亡语/幽魂射手` 的 Bedrock geo，24 骨 / 120 立方体 / 256x256。
 *
 * <p>原始高度 50px（3.1 格），渲染器按 1.9 格碰撞箱缩放到 0.61。
 * 动画：idle / glide / rush / shoot / death。这个模型带弓与弦，拉弓靠 shoot 里的
 * scale 通道把弦拉长，所以基类也采样 scale。
 */
public class WraithArcherModel extends BedrockAnimModel<WraithArcher> {

    private static final String GEO_RESOURCE =
            "/assets/deathwhisper/models/bedrock/spectral_archer.geo.json";
    private static final String ANIMATION_RESOURCE =
            "/assets/deathwhisper/animations/spectral_archer.animation.json";

    /** 由 WraithArcherRenderer 每帧写入的射击进度（0..1）。 */
    public float shootProgress;

    /** 由 WraithArcherRenderer 每帧写入的死亡进度（0..1）。 */
    public float deathProgress;

    public WraithArcherModel(ModelPart root) {
        super(root, GEO_RESOURCE, ANIMATION_RESOURCE);
    }

    public static LayerDefinition createBodyLayer() {
        return BedrockGeoLoader.load(GEO_RESOURCE);
    }

    @Override
    public void setupAnim(WraithArcher entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        resetPose();

        if (this.deathProgress > 0.0F) {
            Clip death = this.clips.get("death");
            if (death != null) {
                applyClip(death, this.deathProgress * death.length, 1.0F);
            }
            return;
        }

        float ageSeconds = ageInTicks / 20.0F;
        float move = Mth.clamp(limbSwingAmount, 0.0F, 1.0F);

        Clip idle = this.clips.get("idle");
        if (idle != null) {
            applyClip(idle, ageSeconds, 1.0F);
        }

        // 这个怪没有腿，移动就是飘：在 idle 上混入 glide。
        Clip glide = this.clips.get("glide");
        if (glide != null && move > 0.001F) {
            applyClip(glide, ageSeconds, Mth.clamp(move * 1.5F, 0.0F, 1.0F));
        }

        // 疾冲：实体加速时把 rush 顶上来，读的是同一套移动量。
        Clip rush = this.clips.get("rush");
        if (rush != null && move > 0.75F) {
            applyClip(rush, ageSeconds, Mth.clamp((move - 0.75F) * 2.0F, 0.0F, 0.6F));
        }

        float shoot = Mth.clamp(this.shootProgress, 0.0F, 1.0F);
        if (shoot > 0.0F) {
            Clip shootClip = this.clips.get("shoot");
            if (shootClip != null) {
                float fadeIn = Mth.clamp(shoot * 8.0F, 0.0F, 1.0F);
                float fadeOut = Mth.clamp((1.0F - shoot) * 5.0F, 0.0F, 1.0F);
                float weight = Math.min(fadeIn, fadeOut);
                applyClip(shootClip, shoot * shootClip.length, weight);
            }
        }

        ModelPart head = part("head");
        if (head != null) {
            head.yRot += netHeadYaw * DEG * 0.25F;
            head.xRot += headPitch * DEG * 0.18F;
        }
    }
}
