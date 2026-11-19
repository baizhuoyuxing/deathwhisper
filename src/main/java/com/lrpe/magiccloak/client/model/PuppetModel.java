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
 * 亡灵傀儡模型：直接采用用户 Blockbench 导出的 {@code 傀儡.jem}（JSON Entity Model）。
 *
 * <p>.jem 的 {@code invertAxis: "xy"} 表示 X、Y 需要翻转，换算规则：
 * <pre>
 *   x_f = -x - w
 *   y_f = 24 - y - h        （24 是脚底的原点高度）
 *   z_f = z
 *   PartPose.offset = (tx, 24 + ty, tz)
 *   最终 addBox 坐标 = (x_f - offsetX, y_f - offsetY, z_f)
 * </pre>
 * texOffs 与 mirror 标记全部照搬 .jem：#right_arm 与 #right_leg 带
 * {@code mirrorTexture: "u"}，用 {@link CubeListBuilder#mirror()} 还原镜像。
 *
 * <p>未接入的部分：.jem 里 headwear 的子模型 {@code rotation}（16×16×1，texOffs (30,47)），
 * 该 UV 区在贴图上是全透明的，且带 90° 绕 X 轴旋转，故暂不加入。
 */
public class PuppetModel extends HumanoidModel<UndeadPuppet> {

    public PuppetModel(ModelPart root) {
        super(root);
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // head: box(-4,24,-4) 8×10×8, texOffs(0,0), translate(0,-24,0)
        root.addOrReplaceChild("head",
                CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(-4.0F, -10.0F, -4.0F, 8.0F, 10.0F, 8.0F)
                        // 鼻块 box(-1,23,-6) 2×4×2, texOffs(24,0)
                        .texOffs(24, 0)
                        .addBox(-1.0F, -3.0F, -6.0F, 2.0F, 4.0F, 2.0F),
                PartPose.ZERO);

        // headwear: 同头 8×10×8, texOffs(32,0), sizeAdd 0.5
        root.addOrReplaceChild("hat",
                CubeListBuilder.create()
                        .texOffs(32, 0)
                        .addBox(-4.0F, -10.0F, -4.0F, 8.0F, 10.0F, 8.0F,
                                CubeDeformation.NONE.extend(0.5F)),
                PartPose.ZERO);

        // body: box(-4,12,-3) 8×12×6, texOffs(16,20)
        //      + 衣服层 box(-4,4,-3) 8×20×6, texOffs(0,38), sizeAdd 0.05
        root.addOrReplaceChild("body",
                CubeListBuilder.create()
                        .texOffs(16, 20)
                        .addBox(-4.0F, 0.0F, -3.0F, 8.0F, 12.0F, 6.0F)
                        .texOffs(0, 38)
                        .addBox(-4.0F, 0.0F, -3.0F, 8.0F, 20.0F, 6.0F,
                                CubeDeformation.NONE.extend(0.05F)),
                PartPose.ZERO);

        // left_arm: box(-8,12,-2) 4×12×4, texOffs(44,22), translate(5,-22,0)，无镜像
        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create()
                        .texOffs(44, 22)
                        .addBox(-1.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(5.0F, 2.0F, 0.0F));

        // right_arm: box(4,12,-2) 4×12×4, texOffs(44,22), translate(-5,-22,0)，mirrorTexture "u"
        root.addOrReplaceChild("right_arm",
                CubeListBuilder.create()
                        .texOffs(44, 22)
                        .mirror()
                        .addBox(-3.0F, -2.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(-5.0F, 2.0F, 0.0F));

        // left_leg: box(-4,0,-2) 4×12×4, texOffs(0,22), translate(2,-12,0)，无镜像
        root.addOrReplaceChild("left_leg",
                CubeListBuilder.create()
                        .texOffs(0, 22)
                        .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(2.0F, 12.0F, 0.0F));

        // right_leg: box(0,0,-2) 4×12×4, texOffs(0,22), translate(-2,-12,0)，mirrorTexture "u"
        root.addOrReplaceChild("right_leg",
                CubeListBuilder.create()
                        .texOffs(0, 22)
                        .mirror()
                        .addBox(-2.0F, 0.0F, -2.0F, 4.0F, 12.0F, 4.0F),
                PartPose.offset(-2.0F, 12.0F, 0.0F));

        return LayerDefinition.create(mesh, 64, 64);
    }
}
