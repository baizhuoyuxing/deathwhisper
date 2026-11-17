package com.lrpe.magiccloak.client.model;

import com.lrpe.magiccloak.invasion.UndeadPuppet;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * 亡灵傀儡的独立模型：标准人形骨架 + 缝合傀儡细节。
 *
 * <p>手动构建 mesh，左右臂 / 腿使用独立 UV（玩家皮肤布局），支持不对称设计：
 * 绷带右臂、尖刺肩甲左臂、胸口发光青色灵魂核心、背部倾斜木桩、紫色破烂上衣。
 *
 * <p>几何尺寸为标准模型的 2 倍、贴图 128x128（高清纹理），渲染时通过
 * {@code scale=0.5} 保持原体型。
 */
public class PuppetModel extends HumanoidModel<UndeadPuppet> {

    public PuppetModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // 标准人形零件（左右使用独立 UV）
        root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-8.0F, -16.0F, -8.0F, 16.0F, 16.0F, 16.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("hat",
                CubeListBuilder.create().texOffs(64, 0)
                        .addBox(-8.0F, -16.0F, -8.0F, 16.0F, 16.0F, 16.0F,
                                CubeDeformation.NONE.extend(1.0F)),
                PartPose.ZERO);
        root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(32, 32)
                        .addBox(-8.0F, 0.0F, -4.0F, 16.0F, 24.0F, 8.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(80, 32)
                        .addBox(-6.0F, -4.0F, -4.0F, 8.0F, 24.0F, 8.0F),
                PartPose.offset(-10.0F, 4.0F, 0.0F));
        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(64, 96)
                        .addBox(-2.0F, -4.0F, -4.0F, 8.0F, 24.0F, 8.0F),
                PartPose.offset(10.0F, 4.0F, 0.0F));
        root.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(0, 32)
                        .addBox(-4.0F, 0.0F, -4.0F, 8.0F, 24.0F, 8.0F),
                PartPose.offset(-3.8F, 24.0F, 0.0F));
        root.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(32, 96)
                        .addBox(-4.0F, 0.0F, -4.0F, 8.0F, 24.0F, 8.0F),
                PartPose.offset(3.8F, 24.0F, 0.0F));

        PartDefinition body = root.getChild("body");
        PartDefinition leftArm = root.getChild("left_arm");

        // 胸口灵魂核心：躯干前方（z 负）突出的扁平方块（10x10x2）
        body.addOrReplaceChild("soul_core",
                CubeListBuilder.create().texOffs(0, 64)
                        .addBox(-5.0F, 4.0F, -6.0F, 10.0F, 10.0F, 2.0F),
                PartPose.ZERO);
        // 背部木桩：从后上方（z 正）伸出，略微向后倾斜
        body.addOrReplaceChild("wood_stake",
                CubeListBuilder.create().texOffs(28, 64)
                        .addBox(-2.0F, -8.0F, 2.0F, 4.0F, 10.0F, 4.0F),
                PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, -0.25F, 0.0F, 0.0F));
        // 紫色上衣破烂下摆：左右不等长
        body.addOrReplaceChild("tear_left",
                CubeListBuilder.create().texOffs(28, 84)
                        .addBox(-8.0F, 24.0F, -5.0F, 4.0F, 4.0F, 2.0F),
                PartPose.ZERO);
        body.addOrReplaceChild("tear_right",
                CubeListBuilder.create().texOffs(36, 92)
                        .addBox(4.0F, 24.0F, 3.0F, 4.0F, 6.0F, 2.0F),
                PartPose.ZERO);

        // 左肩覆盖式尖刺肩甲（观察者右侧）
        leftArm.addOrReplaceChild("shoulder_pad",
                CubeListBuilder.create().texOffs(52, 64)
                        .addBox(-4.0F, -7.0F, -6.0F, 12.0F, 8.0F, 12.0F),
                PartPose.ZERO);
        leftArm.addOrReplaceChild("spike_top",
                CubeListBuilder.create().texOffs(0, 84)
                        .addBox(0.0F, -11.0F, -2.0F, 2.0F, 4.0F, 2.0F),
                PartPose.ZERO);
        leftArm.addOrReplaceChild("spike_out",
                CubeListBuilder.create().texOffs(12, 84)
                        .addBox(5.0F, -6.0F, -2.0F, 4.0F, 2.0F, 2.0F),
                PartPose.ZERO);
        leftArm.addOrReplaceChild("spike_front",
                CubeListBuilder.create().texOffs(0, 92)
                        .addBox(0.0F, -8.0F, -7.0F, 2.0F, 4.0F, 2.0F),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 128, 128);
    }
}
