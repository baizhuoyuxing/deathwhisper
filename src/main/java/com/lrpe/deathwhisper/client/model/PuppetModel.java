package com.lrpe.deathwhisper.client.model;

import com.lrpe.deathwhisper.client.model.bedrock.BedrockAnimModel;
import com.lrpe.deathwhisper.client.model.bedrock.BedrockGeoLoader;
import com.lrpe.deathwhisper.invasion.UndeadPuppet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.util.Mth;

/**
 * 亡灵傀儡（白骷髅）模型：几何来自 `亡语/白骷髅` 的 Bedrock geo，19 骨 / 77 立方体 / 256x256。
 *
 * <p>原始高度 48px（3 格），渲染器按 1.95 格碰撞箱整体缩放。
 * 姿态全部走作者动画：idle / walk / attack / death，模型本身不再手写姿态表。
 */
public class PuppetModel extends BedrockAnimModel<UndeadPuppet> {

    private static final String GEO_RESOURCE =
            "/assets/deathwhisper/models/bedrock/skeleton_white.geo.json";
    private static final String ANIMATION_RESOURCE =
            "/assets/deathwhisper/animations/skeleton_white.animation.json";

    /** 由 PuppetRenderer 每帧写入的攻击进度（0..1）。 */
    public float swingProgress;

    /** 由 PuppetRenderer 每帧写入的死亡进度（0..1）。 */
    public float deathProgress;

    public PuppetModel(ModelPart root) {
        super(root, GEO_RESOURCE, ANIMATION_RESOURCE);
    }

    public static LayerDefinition createBodyLayer() {
        return BedrockGeoLoader.load(GEO_RESOURCE);
    }

    @Override
    public void setupAnim(UndeadPuppet entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        resetPose();

        // 死亡优先：作者 death 已包含塌下/前扑，渲染器关掉了原版整体侧倒。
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

        // 走路用 limbSwing 的相位换算成循环时间；停下时权重归零，腿不会继续摆。
        // 被同伴召集时改播 run（1.0 秒的短周期，步频比 walk 快），实体那边同时 +20% 移速。
        Clip walk = this.clips.get("walk");
        Clip run = this.clips.get("run");
        float cycles = limbSwing * 0.6662F / TWO_PI;
        float gaitWeight = Mth.clamp(move * 1.6F, 0.0F, 1.0F);
        if (run != null && run.length > 0.0F && entity.isRallying() && move > 0.01F) {
            applyClip(run, cycles * run.length, gaitWeight);
        } else if (walk != null && walk.length > 0.0F && move > 0.01F) {
            applyClip(walk, cycles * walk.length, gaitWeight);
        }

        float swing = Mth.clamp(this.swingProgress, 0.0F, 1.0F);
        if (swing > 0.0F) {
            Clip attack = this.clips.get("attack");
            if (attack != null) {
                float weight = Mth.clamp(swing * 8.0F, 0.0F, 1.0F);
                applyClip(attack, swing * attack.length, weight);
            }
        }

        ModelPart head = part("head");
        if (head != null) {
            head.yRot += netHeadYaw * DEG * 0.25F;
            head.xRot += headPitch * DEG * 0.18F;
        }
    }
}
