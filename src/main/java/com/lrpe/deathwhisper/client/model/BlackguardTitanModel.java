package com.lrpe.deathwhisper.client.model;

import com.lrpe.deathwhisper.client.model.bedrock.BedrockAnimModel;
import com.lrpe.deathwhisper.client.model.bedrock.BedrockGeoLoader;
import com.lrpe.deathwhisper.undead.BlackguardTitan;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/**
 * 黑铠殓骸（黑骷髅）模型：几何来自 `亡语/黑骷髅` 的 Bedrock geo，21 骨 / 107 立方体 / 256x256。
 *
 * <p>原始高度 48px（3 格），渲染器按 2.7 格碰撞箱缩放到 0.9。
 * 动画：idle / walk / bash / counter / death；counter 目前没有实体侧进度，
 * 等以后加盾反状态机再接线。
 */
public class BlackguardTitanModel extends BedrockAnimModel<BlackguardTitan> {

    private static final String GEO_RESOURCE =
            "/assets/deathwhisper/models/bedrock/darkbone.geo.json";
    private static final String ANIMATION_RESOURCE =
            "/assets/deathwhisper/animations/darkbone.animation.json";

    /** 由 BlackguardTitanRenderer 每帧写入的攻击进度（0..1）。 */
    public float swingProgress;

    /** 由 BlackguardTitanRenderer 每帧写入的死亡进度（0..1）。 */
    public float deathProgress;

    /** 由 BlackguardTitanRenderer 每帧写入的架盾动画秒数（含 partialTick，帧间平滑）。 */
    public float counterSeconds;

    /** counter 片段自带的起跳/前扑位移整体放大：作者动画里跳 20 unit，乘完约 1.9 格。 */
    private static final float COUNTER_POS_SCALE = 1.5F;

    public BlackguardTitanModel(ModelPart root) {
        super(root, GEO_RESOURCE, ANIMATION_RESOURCE);
    }

    public static LayerDefinition createBodyLayer() {
        return BedrockGeoLoader.load(GEO_RESOURCE);
    }

    @Override
    public void setupAnim(BlackguardTitan entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        resetPose();

        if (this.deathProgress > 0.0F) {
            Clip death = this.clips.get("death");
            if (death != null) {
                applyClip(death, this.deathProgress * death.length, 1.0F);
            }
            return;
        }

        // 架盾反击：时间轴来自实体同步的「已过 tick」+ 本帧 partialTick，
        // 所以 60 帧渲染时不会退化成 20 帧的阶梯播放。
        Clip counter = this.clips.get("counter");
        if (counter != null && entity.isCountering() && this.counterSeconds > 0.0F) {
            applyClip(counter, Math.min(this.counterSeconds, counter.length), 1.0F, 1.0F,
                    COUNTER_POS_SCALE);
            // 长时间停在同一帧会看着发死，架盾段给个很轻的呼吸起伏
            ModelPart pelvis = part("pelvis");
            if (pelvis != null && this.counterSeconds <= BlackguardTitan.COUNTER_GUARD_HOLD + 0.05F) {
                pelvis.y += Mth.sin(ageInTicks * 0.16F) * 0.7F;
            }
            ModelPart counterHead = part("head");
            if (counterHead != null) {
                counterHead.yRot += netHeadYaw * DEG * 0.15F;
                counterHead.xRot += headPitch * DEG * 0.10F;
            }
            return;
        }

        float ageSeconds = ageInTicks / 20.0F;

        Clip idle = this.clips.get("idle");
        if (idle != null) {
            applyClip(idle, ageSeconds, 1.0F);
        }

        // 走路：重甲怪步频低，limbSwingAmount 往往只有 0.2~0.3，
        // 再用实体水平速度兜底，并把权重放大到看得见的幅度。
        float horizontalSpeed = (float) entity.getDeltaMovement().horizontalDistance();
        float move = Mth.clamp(Math.max(limbSwingAmount, horizontalSpeed * 20.0F), 0.0F, 1.0F);
        float gaitWeight = Mth.clamp(move * 2.0F, 0.0F, 1.0F);

        Clip walk = this.clips.get("walk");
        if (walk != null && walk.length > 0.0F && move > 0.02F) {
            float phase;
            if (limbSwingAmount > 0.05F) {
                phase = Mth.positiveModulo(limbSwing, TWO_PI) / TWO_PI;
            } else {
                phase = Mth.positiveModulo(ageSeconds / walk.length, 1.0F);
            }
            applyClip(walk, phase * walk.length, gaitWeight, 1.3F);
        }

        float swing = Mth.clamp(this.swingProgress, 0.0F, 1.0F);
        if (swing > 0.0F && swing < 1.0F) {
            Clip bash = this.clips.get("bash");
            if (bash != null) {
                float weight = Mth.clamp(swing * 8.0F, 0.0F, 1.0F);
                applyClip(bash, swing * bash.length, weight);
            }
        }

        ModelPart head = part("head");
        if (head != null) {
            head.yRot += netHeadYaw * DEG * 0.15F;
            head.xRot += headPitch * DEG * 0.10F;
        }
    }
}

