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
 * 游魂射手的独立模型：标准人形骨架 + 大兜帽与破烂长袍。
 *
 * <p>手动构建 mesh，放大的兜帽罩住头部（正面留黑色面腔），腰部以下展开为
 * 前后不等长、侧面开衩的长袍，底部加不规则垂片，形成披布亡灵的剪影。
 *
 * <p>几何尺寸为标准模型的 2 倍、贴图 128x128（高清纹理），渲染时通过
 * {@code scale=0.5} 保持原体型。
 */
public class WraithArcherModel extends HumanoidModel<WraithArcher> {

    /**
     * 由渲染器每帧写入的「插值后」剩余蓄力 tick。
     *
     * <p>{@code setupAnim} 拿不到 partialTick，直接用同步过来的整数 tick 只有 20Hz，
     * 抬手会一顿一顿。渲染器插值后写进这里，模型只读它。
     */
    public float castTicks = 0.0F;

    public WraithArcherModel(ModelPart root) {
        super(root);
    }

    /**
     * 抬手蓄力：仿唤魔者施法，双臂高举至头顶、略向外张开、头轻微后仰。
     * 只覆盖蓄力这一段，未蓄力时完全沿用 {@link HumanoidModel} 的走路／挥手。
     */
    @Override
    public void setupAnim(WraithArcher entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        super.setupAnim(entity, limbSwing, limbSwingAmount, ageInTicks, netHeadYaw, headPitch);

        float cast = this.castTicks;
        if (cast <= 0.0F) {
            return;
        }
        // 0 → 1 的蓄力进度；前 60% 抬满，之后保持高举直到出手
        float progress = 1.0F - cast / (float) WraithArcher.CAST_DURATION;
        float rise = Mth.clamp(progress / 0.6F, 0.0F, 1.0F);

        this.rightArm.xRot = -2.55F * rise;
        this.leftArm.xRot = -2.55F * rise;
        this.rightArm.zRot = -0.32F * rise;
        this.leftArm.zRot = 0.32F * rise;
        this.rightArm.yRot = -0.18F * rise;
        this.leftArm.yRot = 0.18F * rise;

        this.head.xRot = -0.30F * rise;
        // 上身随抬手微微后仰
        this.body.xRot = -0.12F * rise;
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
                CubeListBuilder.create().texOffs(80, 32)
                        .addBox(-8.0F, 0.0F, -4.0F, 16.0F, 24.0F, 8.0F),
                PartPose.ZERO);
        root.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(96, 64)
                        .addBox(-6.0F, -4.0F, -4.0F, 8.0F, 24.0F, 8.0F),
                PartPose.offset(-10.0F, 4.0F, 0.0F));
        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(0, 72)
                        .addBox(-2.0F, -4.0F, -4.0F, 8.0F, 24.0F, 8.0F),
                PartPose.offset(10.0F, 4.0F, 0.0F));
        root.addOrReplaceChild("right_leg",
                CubeListBuilder.create().texOffs(32, 72)
                        .addBox(-4.0F, 0.0F, -4.0F, 8.0F, 24.0F, 8.0F),
                PartPose.offset(-3.8F, 24.0F, 0.0F));
        root.addOrReplaceChild("left_leg",
                CubeListBuilder.create().texOffs(64, 72)
                        .addBox(-4.0F, 0.0F, -4.0F, 8.0F, 24.0F, 8.0F),
                PartPose.offset(3.8F, 24.0F, 0.0F));

        PartDefinition head = root.getChild("head");
        PartDefinition body = root.getChild("body");

        // 大兜帽：整体放大罩住头部，正面面腔由纹理绘成黑色
        head.addOrReplaceChild("hood",
                CubeListBuilder.create().texOffs(0, 32)
                        .addBox(-10.0F, -18.0F, -10.0F, 20.0F, 20.0F, 20.0F,
                                new CubeDeformation(1.0F)),
                PartPose.ZERO);

        // 长袍后摆（更长）/ 前摆（略短）
        body.addOrReplaceChild("robe_back",
                CubeListBuilder.create().texOffs(0, 104)
                        .addBox(-9.0F, 22.0F, 4.0F, 18.0F, 18.0F, 2.0F),
                PartPose.ZERO);
        body.addOrReplaceChild("robe_front",
                CubeListBuilder.create().texOffs(40, 104)
                        .addBox(-9.0F, 22.0F, -6.0F, 18.0F, 14.0F, 2.0F),
                PartPose.ZERO);
        // 长袍两侧：连接前后，侧面开衩
        body.addOrReplaceChild("robe_side_l",
                CubeListBuilder.create().texOffs(80, 104)
                        .addBox(-10.0F, 22.0F, -5.0F, 2.0F, 14.0F, 10.0F),
                PartPose.ZERO);
        body.addOrReplaceChild("robe_side_r",
                CubeListBuilder.create().texOffs(104, 104)
                        .addBox(8.0F, 22.0F, -5.0F, 2.0F, 14.0F, 10.0F),
                PartPose.ZERO);

        // 破烂垂片：后摆两枚、前摆两枚，不等长
        body.addOrReplaceChild("tatter_1",
                CubeListBuilder.create().texOffs(40, 120)
                        .addBox(-8.0F, 40.0F, 4.0F, 2.0F, 6.0F, 2.0F),
                PartPose.ZERO);
        body.addOrReplaceChild("tatter_2",
                CubeListBuilder.create().texOffs(48, 120)
                        .addBox(-2.0F, 40.0F, 4.0F, 2.0F, 4.0F, 2.0F),
                PartPose.ZERO);
        body.addOrReplaceChild("tatter_3",
                CubeListBuilder.create().texOffs(56, 120)
                        .addBox(4.0F, 36.0F, -6.0F, 2.0F, 4.0F, 2.0F),
                PartPose.ZERO);
        body.addOrReplaceChild("tatter_4",
                CubeListBuilder.create().texOffs(64, 120)
                        .addBox(7.0F, 36.0F, -6.0F, 2.0F, 6.0F, 2.0F),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 128, 128);
    }
}
