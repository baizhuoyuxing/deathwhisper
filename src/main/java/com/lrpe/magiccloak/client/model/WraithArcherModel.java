package com.lrpe.magiccloak.client.model;

import com.lrpe.magiccloak.undead.WraithArcher;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * 游魂射手模型：按用户在 Blockbench 制作并导出的 {@code 射手.bbmodel / 射手.jem}
 * 1:1 转换而来（OptiFine 实体格式，64x64 box UV，标准人型尺寸）。
 *
 * <p>转换规则（invertAxis "xy"）：
 * 翻转坐标 x_f=-x-w, y_f=24-y-h, z_f=z；PartPose=(tx, 24+ty, tz)；
 * addBox=(x_f-offsetX, y_f-offsetY, z_f)。各部件使用独立 texOffs，
 * 该模型 jem 未声明 mirrorTexture，因此不做镜像。
 */
public class WraithArcherModel extends HumanoidModel<WraithArcher> {

    /**
     * 由渲染器每帧写入的「插值后」剩余蓄力 tick。
     */
    public float castTicks = 0.0F;

    /**
     * 平滑后的抬手幅度 0..1。
     *
     * <p>直接拿 20Hz 的剩余 tick 算角度会一帧一跳；蓄力结束瞬间剩余归零又会让
     * 手臂从头顶硬切回站立姿势。这里每帧向目标幅度靠拢，起手和落手都是连续过渡。
     */
    private float castRise = 0.0F;

    public WraithArcherModel(ModelPart root) {
        super(root);
    }

    /**
     * 抬手蓄力：仿唤魔者施法，双臂高举至头顶、略向外张开、头轻微后仰。
     * 未蓄力时完全沿用 {@link HumanoidModel} 的走路／挥手。
     */
    @Override
    public void setupAnim(WraithArcher entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

        float remain = this.castTicks;
        float target = 0.0F;
        if (remain > 0.0F) {
            float progress = 1.0F - remain / (float) WraithArcher.CAST_DURATION;
            target = Mth.clamp(progress / 0.6F, 0.0F, 1.0F);
        }

        // 每帧向目标幅度靠拢，约 4~8 帧完成过渡，起手和落手都不会出现跳变
        this.castRise += (target - this.castRise) * 0.22F;
        if (this.castRise < 0.002F) {
            this.castRise = 0.0F;
        } else if (this.castRise > 0.998F) {
            this.castRise = 1.0F;
        }

        float rise = this.castRise;

        // 手臂的 yRot/zRot 不会被 HumanoidModel 复位，每帧都按当前幅度显式写入，
        // 避免蓄力结束后残留一个歪着的肩膀
        this.rightArm.zRot = -0.32F * rise;
        this.leftArm.zRot = 0.32F * rise;
        this.rightArm.yRot = -0.18F * rise;
        this.leftArm.yRot = 0.18F * rise;

        if (rise <= 0.0F) {
            return;
        }

        // 从当前（走路/挥手）姿势插值到抬手姿势，而不是直接覆盖
        this.rightArm.xRot = Mth.lerp(rise, this.rightArm.xRot, -2.55F);
        this.leftArm.xRot = Mth.lerp(rise, this.leftArm.xRot, -2.55F);

        this.head.xRot += -0.30F * rise;
        this.body.xRot += -0.12F * rise;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // ===== head（PartPose ZERO）=====
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F)
                        .texOffs(0, 32)
                        .addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F,
                                new CubeDeformation(0.2F)),
                PartPose.ZERO);
        // headwear 组在 jem 中无 box，仅保留空 part 以满足 HumanoidModel 查找
        root.addOrReplaceChild("hat",
                CubeListBuilder.create(),
                PartPose.ZERO);

        // ===== body（PartPose ZERO）=====
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create()
                        .texOffs(16, 16)
                        .addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F)
                        .texOffs(28, 0)
                        .addBox(-4.0F, 10.0F, -2.0F, 8.0F, 1.0F, 4.0F)
                        .texOffs(16, 48)
                        .addBox(-4.0F, 0.0F, -2.0F, 8.0F, 12.0F, 4.0F,
                                new CubeDeformation(0.025F)),
                PartPose.ZERO);

        // ===== right_arm（PartPose (-5.5, 2, 0)）=====
        root.addOrReplaceChild("right_arm",
                CubeListBuilder.create()
                        .texOffs(40, 16)
                        .addBox(-1.0F, -2.0F, -1.0F, 2.0F, 12.0F, 2.0F)
                        .texOffs(42, 33)
                        .addBox(-1.55F, -2.025F, -1.5F, 3.0F, 12.0F, 3.0F),
                PartPose.offset(-5.5F, 2.0F, 0.0F));

        // ===== left_arm（PartPose (5.5, 2, 0)）=====
        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create()
                        .texOffs(56, 16)
                        .addBox(-1.0F, -2.0F, -1.0F, 2.0F, 12.0F, 2.0F)
                        .texOffs(40, 48)
                        .addBox(-1.45F, -2.025F, -1.5F, 3.0F, 12.0F, 3.0F),
                PartPose.offset(5.5F, 2.0F, 0.0F));

        // ===== right_leg（PartPose (-2, 12, 0)）=====
        root.addOrReplaceChild("right_leg",
                CubeListBuilder.create()
                        .texOffs(0, 16)
                        .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 12.0F, 2.0F)
                        .texOffs(0, 49)
                        .addBox(-1.5F, 0.0F, -1.5F, 3.0F, 12.0F, 3.0F),
                PartPose.offset(-2.0F, 12.0F, 0.0F));

        // ===== left_leg（PartPose (2, 12, 0)）=====
        root.addOrReplaceChild("left_leg",
                CubeListBuilder.create()
                        .texOffs(0, 16)
                        .addBox(-1.0F, 0.0F, -1.0F, 2.0F, 12.0F, 2.0F)
                        .texOffs(4, 49)
                        .addBox(-1.5F, 0.0F, -1.5F, 3.0F, 12.0F, 3.0F),
                PartPose.offset(2.0F, 12.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }
}
