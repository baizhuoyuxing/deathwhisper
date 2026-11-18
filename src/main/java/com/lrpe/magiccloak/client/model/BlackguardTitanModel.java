package com.lrpe.magiccloak.client.model;

import com.lrpe.magiccloak.undead.BlackguardTitan;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * 黑铠殓骸的独立模型：铁傀儡式粗壮骨架，全身黑铁重甲。
 *
 * <p>对照参考图：带双角与护鼻的头盔、覆盖双肩的带刺肩甲、分块胸甲与红色竖条、
 * 多段超长手臂与拳甲、短粗腿与膝盖甲，背部披风和旗杆破旗。
 */
public class BlackguardTitanModel extends HierarchicalModel<BlackguardTitan> {

    /**
     * 由渲染器每帧写入的「插值后」挥击进度（0~1）。
     *
     * <p>{@code setupAnim} 拿不到 partialTick，直接用 {@code entity.attackAnim} 只有 20Hz，
     * 一秒 20 帧的动作在 60FPS 下会顿成齿轮。渲染器在 render 里用
     * {@code entity.getAttackAnim(partialTick)} 算好平滑值写进这里，模型只读它。
     */
    public float swingProgress = 0.0F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart rightLeg;
    private final ModelPart leftLeg;

    public BlackguardTitanModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.rightLeg = root.getChild("right_leg");
        this.leftLeg = root.getChild("left_leg");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // 头盔主甲 + 护鼻
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-4.0F, -12.0F, -5.5F, 8.0F, 10.0F, 8.0F)
                        .texOffs(24, 0)
                        .addBox(-1.0F, -5.0F, -7.5F, 2.0F, 4.0F, 2.0F),
                PartPose.offset(0.0F, -7.0F, -2.0F));
        // 头盔顶部双角
        head.addOrReplaceChild("horn_l",
                CubeListBuilder.create().texOffs(0, 84)
                        .addBox(-3.5F, -14.0F, -3.0F, 2.0F, 2.0F, 2.0F),
                PartPose.ZERO);
        head.addOrReplaceChild("horn_r",
                CubeListBuilder.create().texOffs(10, 84)
                        .addBox(1.5F, -14.0F, -3.0F, 2.0F, 2.0F, 2.0F),
                PartPose.ZERO);

        // 胸甲主甲 + 腰腹外扩
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 40)
                        .addBox(-9.0F, -2.0F, -6.0F, 18.0F, 12.0F, 11.0F)
                        .texOffs(0, 70)
                        .addBox(-4.5F, 10.0F, -3.0F, 9.0F, 5.0F, 6.0F,
                                new CubeDeformation(0.5F)),
                PartPose.offset(0.0F, -7.0F, 0.0F));

        // 胸前红色竖条
        body.addOrReplaceChild("red_crest",
                CubeListBuilder.create().texOffs(0, 100)
                        .addBox(-1.0F, -2.0F, -6.5F, 2.0F, 10.0F, 1.0F),
                PartPose.ZERO);
        // 背部披风
        body.addOrReplaceChild("cape",
                CubeListBuilder.create().texOffs(82, 36)
                        .addBox(-7.0F, -2.0F, 5.5F, 14.0F, 14.0F, 1.0F),
                PartPose.ZERO);

        // 双肩覆盖式肩甲
        body.addOrReplaceChild("shoulder_l",
                CubeListBuilder.create().texOffs(82, 0)
                        .addBox(-13.0F, -4.0F, -5.0F, 7.0F, 6.0F, 9.0F),
                PartPose.ZERO);
        body.addOrReplaceChild("shoulder_r",
                CubeListBuilder.create().texOffs(82, 18)
                        .addBox(6.0F, -4.0F, -5.0F, 7.0F, 6.0F, 9.0F),
                PartPose.ZERO);
        // 肩甲尖刺（每肩两枚）
        body.addOrReplaceChild("spike_l1",
                CubeListBuilder.create().texOffs(0, 90)
                        .addBox(-12.0F, -7.0F, -2.0F, 2.0F, 3.0F, 2.0F),
                PartPose.ZERO);
        body.addOrReplaceChild("spike_l2",
                CubeListBuilder.create().texOffs(8, 90)
                        .addBox(-9.0F, -7.0F, 2.0F, 2.0F, 3.0F, 2.0F),
                PartPose.ZERO);
        body.addOrReplaceChild("spike_r1",
                CubeListBuilder.create().texOffs(16, 90)
                        .addBox(7.0F, -7.0F, -2.0F, 2.0F, 3.0F, 2.0F),
                PartPose.ZERO);
        body.addOrReplaceChild("spike_r2",
                CubeListBuilder.create().texOffs(24, 90)
                        .addBox(10.0F, -7.0F, 2.0F, 2.0F, 3.0F, 2.0F),
                PartPose.ZERO);

        // 背部旗杆 + 破烂旗面
        body.addOrReplaceChild("banner_pole",
                CubeListBuilder.create().texOffs(82, 90)
                        .addBox(4.0F, -6.0F, 5.0F, 1.0F, 18.0F, 1.0F),
                PartPose.ZERO);
        body.addOrReplaceChild("banner_cloth",
                CubeListBuilder.create().texOffs(90, 90)
                        .addBox(5.0F, -5.0F, 5.5F, 8.0F, 11.0F, 1.0F),
                PartPose.ZERO);

        // 右臂（超长）+ 拳甲
        root.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(60, 21)
                        .addBox(-13.0F, -2.5F, -3.0F, 4.0F, 30.0F, 6.0F),
                PartPose.offset(0.0F, -7.0F, 0.0F));
        addFist(root, "right_fist", -14.0F, 82, 54);

        // 左臂（超长）+ 拳甲
        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(60, 58)
                        .addBox(9.0F, -2.5F, -3.0F, 4.0F, 30.0F, 6.0F),
                PartPose.offset(0.0F, -7.0F, 0.0F));
        addFist(root, "left_fist", 8.0F, 82, 72);

        // 短粗腿 + 膝盖甲
        root.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(37, 0)
                        .addBox(-3.5F, -3.0F, -3.0F, 6.0F, 16.0F, 5.0F)
                        .texOffs(10, 100)
                        .addBox(-3.5F, -2.0F, -4.0F, 6.0F, 5.0F, 1.0F),
                PartPose.offset(-4.0F, 11.0F, 0.0F));
        root.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(60, 0)
                        .addBox(-3.5F, -3.0F, -3.0F, 6.0F, 16.0F, 5.0F)
                        .texOffs(26, 100)
                        .addBox(-3.5F, -2.0F, -4.0F, 6.0F, 5.0F, 1.0F),
                PartPose.offset(5.0F, 11.0F, 0.0F));

        return LayerDefinition.create(mesh, 128, 128);
    }

    private static void addFist(PartDefinition root, String name, float x, int u, int v) {
        // 拳甲挂在对应手臂下，随手臂一起摆动
        PartDefinition arm = root.getChild(name.startsWith("right") ? "right_arm" : "left_arm");
        arm.addOrReplaceChild(name,
                CubeListBuilder.create().texOffs(u, v)
                        .addBox(x, 24.0F, -4.0F, 6.0F, 7.0F, 8.0F),
                PartPose.ZERO);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(BlackguardTitan entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180.0F);
        this.head.xRot = headPitch * ((float) Math.PI / 180.0F);

        this.rightLeg.xRot = -1.5F * Mth.triangleWave(limbSwing, 13.0F) * limbSwingAmount;
        this.leftLeg.xRot = 1.5F * Mth.triangleWave(limbSwing, 13.0F) * limbSwingAmount;
        this.rightArm.xRot =
                (-0.2F + 1.5F * Mth.triangleWave(limbSwing, 13.0F)) * limbSwingAmount;
        this.leftArm.xRot =
                (-0.2F - 1.5F * Mth.triangleWave(limbSwing, 13.0F)) * limbSwingAmount;

        // 攻击动作：慢举过顶（蓄力）→ 急砸而下（爆发）→ 回位，由 attackAnim 0→1 驱动。
        // 时长由 BlackguardTitan.getCurrentSwingDuration() 拉长到 20 tick。
        // 手臂 pivot 在肩部 (0,-7,0)，xRot 负值是向后上方抬。
        float swing = this.swingProgress;
        if (swing > 0.0F && swing < 1.0F) {
            float armRot;
            float lean;
            if (swing < 0.55F) {
                // 0 - 0.55：easeOut 慢举，越接近顶点越慢，末尾几乎定住 = 蓄力
                float t = swing / 0.55F;
                float e = 1.0F - (1.0F - t) * (1.0F - t);
                armRot = Mth.lerp(e, 0.0F, -2.62F);
                lean = -0.10F * e;
            } else if (swing < 0.72F) {
                // 0.55 - 0.72：easeIn 急砸，越往后越快
                float t = (swing - 0.55F) / 0.17F;
                armRot = Mth.lerp(t * t, -2.62F, 0.72F);
                lean = Mth.lerp(t, -0.10F, 0.22F);
            } else {
                // 0.72 - 1：砸完短暂停顿后回位
                float t = (swing - 0.72F) / 0.28F;
                armRot = Mth.lerp(t, 0.72F, 0.0F);
                lean = Mth.lerp(t, 0.22F, 0.0F);
            }
            this.rightArm.xRot = armRot;
            this.leftArm.xRot = armRot;
            this.rightArm.zRot = -0.14F;
            this.leftArm.zRot = 0.14F;
            this.body.xRot = lean;
        }
    }
}
