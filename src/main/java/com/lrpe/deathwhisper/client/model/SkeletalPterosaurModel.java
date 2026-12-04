package com.lrpe.deathwhisper.client.model;

import com.lrpe.deathwhisper.client.model.bedrock.BedrockAnimModel;
import com.lrpe.deathwhisper.client.model.bedrock.BedrockGeoLoader;
import com.lrpe.deathwhisper.undead.SkeletalPterosaur;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/**
 * 骸骨翼龙（骨龙）模型：几何来自 `亡语/骨龙` 的 Bedrock geo，51 骨 / 161 立方体 / 256x256。
 *
 * <p>原始高度 41px（约 2.6 格）但翼展很大，渲染器不加缩放，靠实体碰撞箱兜住。
 * 动画：idle / walk / fly / attack / attack_air；飞行与地面姿态按 {@code getFlightBlend()}
 * 在 idle 与 fly 之间过渡，啄击时按是否离地选 attack_air 或 attack。
 */
public class SkeletalPterosaurModel extends BedrockAnimModel<SkeletalPterosaur> {

    private static final String GEO_RESOURCE =
            "/assets/deathwhisper/models/bedrock/wyvern.geo.json";
    private static final String ANIMATION_RESOURCE =
            "/assets/deathwhisper/animations/wyvern.animation.json";

    /** 平滑后的飞行权重 0..1。 */
    private float flyBlend;

    /** 平滑后的叼抓权重 0..1。 */
    private float grabBlend;

    /** 渲染器每帧写入的插值啄击进度；<0 时退回 20Hz 实体进度。 */
    public float renderStrikeProgress = -1.0F;

    private float smoothedStrike;

    public SkeletalPterosaurModel(ModelPart root) {
        super(root, GEO_RESOURCE, ANIMATION_RESOURCE);
    }

    public static LayerDefinition createBodyLayer() {
        return BedrockGeoLoader.load(GEO_RESOURCE);
    }

    @Override
    public void setupAnim(SkeletalPterosaur entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        resetPose();

        float ageSeconds = ageInTicks / 20.0F;
        float flyTarget = Mth.clamp(entity.getFlightBlend(), 0.0F, 1.0F);
        float grabTarget = entity.isGrabbing() ? 1.0F : 0.0F;
        this.flyBlend += (flyTarget - this.flyBlend) * 0.25F;
        this.grabBlend += (grabTarget - this.grabBlend) * 0.35F;

        Clip idle = this.clips.get("idle");
        if (idle != null) {
            applyClip(idle, ageSeconds, 1.0F);
        }

        // 飞行：整段 fly 动画带扇翼与尾摆，按 flyBlend 覆盖 idle。
        Clip fly = this.clips.get("fly");
        if (fly != null && this.flyBlend > 0.001F) {
            applyClip(fly, ageSeconds, this.flyBlend);
        }

        // 地面：walk 相位由 limbSwing 或踱步时间驱动。
        Clip walk = this.clips.get("walk");
        float ground = 1.0F - Math.max(this.flyBlend, this.grabBlend);
        if (walk != null && walk.length > 0.0F && ground > 0.02F) {
            float phase;
            if (limbSwingAmount > 0.05F) {
                phase = Mth.positiveModulo(limbSwing, TWO_PI) / TWO_PI;
            } else {
                phase = Mth.positiveModulo(ageSeconds / walk.length, 1.0F);
            }
            float weight = entity.isShuffling()
                    ? ground
                    : ground * Mth.clamp(limbSwingAmount * 3.0F, 0.0F, 1.0F);
            if (weight > 0.02F) {
                applyClip(walk, phase * walk.length, weight);
            }
        }

        // 啄击：渲染端帧间插值优先；曲线抬到 sin(pi*t) 让起手和收手都自然。
        float strike = this.renderStrikeProgress >= 0.0F
                ? this.renderStrikeProgress : entity.getStrikeProgress();
        this.smoothedStrike += (strike - this.smoothedStrike) * 0.5F;
        if (this.smoothedStrike > 0.01F) {
            Clip attack = this.flyBlend > 0.5F ? this.clips.get("attack_air") : this.clips.get("attack");
            if (attack != null) {
                float curve = Mth.sin(Mth.clamp(this.smoothedStrike, 0.0F, 1.0F) * (float) Math.PI);
                applyClip(attack, Mth.clamp(this.smoothedStrike, 0.0F, 1.0F) * attack.length, curve);
            }
        }

        // 叼抓：把头和颈往前压，配合实体侧把目标叼在爪上。
        if (this.grabBlend > 0.001F) {
            ModelPart grabNeck = part("neck_2");
            ModelPart grabHead = part("head");
            ModelPart grabJaw = part("jaw");
            if (grabNeck != null) {
                grabNeck.xRot += 18.0F * DEG * this.grabBlend;
            }
            if (grabHead != null) {
                grabHead.xRot += 10.0F * DEG * this.grabBlend;
            }
            if (grabJaw != null) {
                grabJaw.xRot += 24.0F * DEG * this.grabBlend;
            }
        }

        ModelPart head = part("head");
        ModelPart neck2 = part("neck_2");
        ModelPart neck3 = part("neck_3");
        if (head != null) {
            head.yRot += netHeadYaw * DEG * 0.6F;
            head.xRot += headPitch * DEG * 0.28F;
        }
        if (neck2 != null) {
            neck2.yRot += netHeadYaw * DEG * 0.22F;
        }
        if (neck3 != null) {
            neck3.yRot += netHeadYaw * DEG * 0.22F;
        }
    }
}
