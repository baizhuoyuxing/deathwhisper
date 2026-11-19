package com.lrpe.magiccloak.client.model;

import com.lrpe.magiccloak.undead.Necromancer;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * 亡灵法师模型：由 build/bbmodel/necromancer_replica.bbmodel 逐箱体翻译。
 *
 * <p>七个体块：头、躯干、下摆、左右臂、左右腿。正面对应概念图 1:1 像素，
 * 其余五面是程序化布料/骨纹，所以 3/4 视角也有体积。
 *
 * <p>高度 71 unit（约 4.4 格），脚底在 y=0，向上为负。每个部位有自己的 pivot：
 * 头在脖子、躯干在腰、下摆与腿在胯、手臂在肩。
 */
public class NecromancerModel extends HierarchicalModel<Necromancer> {

    public float castProgress = 0.0F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart body;
    private final ModelPart skirt;
    private final ModelPart armL;
    private final ModelPart armR;
    private final ModelPart legL;
    private final ModelPart legR;

    public NecromancerModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.body = root.getChild("body");
        this.skirt = root.getChild("skirt");
        this.armL = root.getChild("arm_l");
        this.armR = root.getChild("arm_r");
        this.legL = root.getChild("leg_l");
        this.legR = root.getChild("leg_r");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create()
                .texOffs(1, 1).addBox(-9.0F, 7.0F, -8.0F, 19.0F, 17.0F, 19.0F)
                , PartPose.offset(0.0F, -54.0F, 0.0F));

        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create()
                .texOffs(80, 1).addBox(-10.0F, 8.0F, -7.0F, 20.0F, 16.0F, 15.0F)
                , PartPose.offset(0.0F, -38.0F, 0.0F));

        PartDefinition skirt = root.addOrReplaceChild("skirt",
                CubeListBuilder.create()
                .texOffs(153, 1).addBox(-9.0F, 6.0F, -8.0F, 19.0F, 18.0F, 17.0F)
                , PartPose.offset(0.0F, -20.0F, 0.0F));

        PartDefinition arm_l = root.addOrReplaceChild("arm_l",
                CubeListBuilder.create()
                .texOffs(228, 1).addBox(-3.0F, 24.0F, -10.0F, 6.0F, 24.0F, 6.0F)
                , PartPose.offset(-13.0F, -54.0F, 0.0F));

        PartDefinition arm_r = root.addOrReplaceChild("arm_r",
                CubeListBuilder.create()
                .texOffs(255, 1).addBox(-3.0F, 24.0F, -10.0F, 6.0F, 24.0F, 6.0F)
                , PartPose.offset(13.0F, -54.0F, 0.0F));

        PartDefinition leg_l = root.addOrReplaceChild("leg_l",
                CubeListBuilder.create()
                .texOffs(282, 1).addBox(-4.0F, 24.0F, -4.0F, 7.0F, 20.0F, 8.0F)
                , PartPose.offset(-4.0F, -20.0F, 0.0F));

        PartDefinition leg_r = root.addOrReplaceChild("leg_r",
                CubeListBuilder.create()
                .texOffs(315, 1).addBox(-3.0F, 24.0F, -4.0F, 7.0F, 20.0F, 8.0F)
                , PartPose.offset(4.0F, -20.0F, 0.0F));


        return LayerDefinition.create(mesh, 1024, 1024);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(Necromancer entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        float d2r = (float) (Math.PI / 180.0);

        // 头跟随视线
        this.head.yRot = netHeadYaw * d2r;
        this.head.xRot = headPitch * d2r;

        // 走路：两腿反向摆，躯干轻微前倾，下摆跟随
        float swing = limbSwingAmount;
        float step = Mth.cos(limbSwing) * 0.6F * swing;
        this.legL.xRot = step;
        this.legR.xRot = -step;
        this.body.xRot = -step * 0.12F;
        this.skirt.xRot = step * 0.22F;
        this.skirt.zRot = Mth.cos(limbSwing * 0.5F) * 0.1F * swing;

        // 手臂：走动时小幅反向摆动
        this.armL.xRot = -step * 0.35F;
        this.armR.xRot = step * 0.35F;
        this.armL.zRot = 0.12F;
        this.armR.zRot = -0.12F;

        // 待机：袍摆与手臂轻飘，模型本身不位移，保证脚贴地
        this.body.xRot += Mth.cos(ageInTicks * 0.09F) * 0.012F;
        this.skirt.zRot += Mth.cos(ageInTicks * 0.11F) * 0.05F;

        // 施法：低头 + 双臂前抬
        float cast = this.castProgress;
        if (cast > 0.0F) {
            float e = cast * cast * (3.0F - 2.0F * cast);
            this.head.xRot += e * 0.14F;
            this.armL.xRot += -e * 0.85F;
            this.armR.xRot += -e * 0.85F;
            this.armL.zRot += e * 0.18F;
            this.armR.zRot += -e * 0.18F;
            this.body.xRot += -e * 0.06F;
        }
    }
}
