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
 * 亡灵法师的独立模型：修长、披袍、持杖的骷髅施法者。
 *
 * <p>结构分四段：兜帽包裹的骷髅头（露出下颌与发光眼）、窄肩长袍上身、
 * 下摆宽大且带破口的袍裙、宽袖长臂；右手握一根高过头顶的法杖，杖顶悬一颗魂珠。
 *
 * <p>整体在渲染器里缩放 0.82，使模型高度落在 2.6 格附近，与实体碰撞箱一致。
 */
public class NecromancerModel extends HierarchicalModel<Necromancer> {

    /**
     * 由渲染器每帧写入的「插值后」施法进度（0~1）。
     *
     * <p>{@code setupAnim} 拿不到 partialTick，直接读 20Hz 的实体字段会在 60FPS 下顿成齿轮，
     * 由渲染器算好平滑值写进来，模型只负责读。
     */
    public float castProgress = 0.0F;

    private final ModelPart root;
    private final ModelPart head;
    private final ModelPart hood;
    private final ModelPart body;
    private final ModelPart robe;
    private final ModelPart rightArm;
    private final ModelPart leftArm;
    private final ModelPart staff;
    private final ModelPart orb;

    public NecromancerModel(ModelPart root) {
        this.root = root;
        this.head = root.getChild("head");
        this.hood = this.head.getChild("hood");
        this.body = root.getChild("body");
        this.robe = root.getChild("robe");
        this.rightArm = root.getChild("right_arm");
        this.leftArm = root.getChild("left_arm");
        this.staff = this.rightArm.getChild("staff");
        this.orb = this.staff.getChild("orb");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // ---- 骷髅头（兜帽包裹，只露正面）----
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-3.5F, -9.0F, -3.5F, 7.0F, 9.0F, 7.0F)
                        // 下颌前突
                        .texOffs(22, 0)
                        .addBox(-2.5F, -1.0F, -5.0F, 5.0F, 3.0F, 2.0F),
                PartPose.offset(0.0F, -14.0F, 0.0F));

        // 兜帽：罩住头顶与后脑，前缘压低到眉骨
        head.addOrReplaceChild("hood",
                CubeListBuilder.create().texOffs(0, 20)
                        .addBox(-4.5F, -11.0F, -4.5F, 9.0F, 5.0F, 9.0F)
                        .texOffs(0, 34)
                        .addBox(-4.5F, -6.0F, 2.0F, 9.0F, 8.0F, 3.0F)
                        // 兜帽尖
                        .texOffs(24, 20)
                        .addBox(-1.5F, -14.0F, -1.5F, 3.0F, 4.0F, 3.0F),
                PartPose.ZERO);

        // ---- 长袍上身：窄肩、下收的躯干 ----
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 46)
                        .addBox(-6.0F, -12.0F, -3.5F, 12.0F, 18.0F, 7.0F),
                PartPose.offset(0.0F, 6.0F, 0.0F));

        // 胸前骨扣装饰
        body.addOrReplaceChild("clasp",
                CubeListBuilder.create().texOffs(34, 46)
                        .addBox(-1.5F, -10.0F, -4.0F, 3.0F, 3.0F, 1.0F),
                PartPose.ZERO);
        // 背部立领
        body.addOrReplaceChild("collar",
                CubeListBuilder.create().texOffs(44, 46)
                        .addBox(-5.0F, -13.0F, 3.0F, 10.0F, 6.0F, 1.0F),
                PartPose.ZERO);

        // ---- 袍裙：下摆宽大，带前开衩 ----
        root.addOrReplaceChild("robe",
                CubeListBuilder.create().texOffs(0, 72)
                        .addBox(-7.0F, 0.0F, -5.0F, 14.0F, 18.0F, 10.0F),
                PartPose.offset(0.0F, 6.0F, 0.0F));

        // ---- 右臂（持杖）+ 宽袖 ----
        PartDefinition rightArm = root.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(48, 0)
                        .addBox(-9.5F, -11.0F, -2.0F, 4.0F, 22.0F, 4.0F)
                        .texOffs(48, 20)
                        .addBox(-10.5F, -11.5F, -2.5F, 6.0F, 9.0F, 5.0F),
                PartPose.offset(0.0F, -8.0F, 0.0F));

        // ---- 左臂 + 宽袖 ----
        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(64, 0)
                        .addBox(5.5F, -11.0F, -2.0F, 4.0F, 22.0F, 4.0F)
                        .texOffs(64, 20)
                        .addBox(4.5F, -11.5F, -2.5F, 6.0F, 9.0F, 5.0F),
                PartPose.offset(0.0F, -8.0F, 0.0F));

        // ---- 法杖：握在右手，杆身直立到头顶之上 ----
        PartDefinition staff = rightArm.addOrReplaceChild("staff",
                CubeListBuilder.create().texOffs(80, 0)
                        .addBox(-9.0F, 8.0F, -1.0F, 2.0F, 34.0F, 2.0F),
                PartPose.ZERO);
        // 杖顶横枝
        staff.addOrReplaceChild("staff_crown",
                CubeListBuilder.create().texOffs(88, 0)
                        .addBox(-11.0F, 6.0F, -1.0F, 6.0F, 2.0F, 2.0F),
                PartPose.ZERO);
        // 魂珠
        staff.addOrReplaceChild("orb",
                CubeListBuilder.create().texOffs(88, 12)
                        .addBox(-10.0F, 3.0F, -2.5F, 5.0F, 4.0F, 5.0F),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(Necromancer entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        this.head.yRot = netHeadYaw * ((float) Math.PI / 180.0F);
        this.head.xRot = headPitch * ((float) Math.PI / 180.0F);

        // 袍摆随行走轻微前后摆
        this.robe.xRot = Mth.cos(limbSwing * 0.6F) * 0.06F * limbSwingAmount;

        // 双臂轻微摆动
        this.rightArm.xRot = Mth.cos(limbSwing * 0.5F) * 0.05F * limbSwingAmount;
        this.leftArm.xRot = -Mth.cos(limbSwing * 0.5F) * 0.05F * limbSwingAmount;

        // 待机呼吸：法杖随呼吸微微起伏
        float breathe = Mth.sin(ageInTicks * 0.09F) * 0.03F;

        // 施法：右臂抬到前上方，法杖前送，魂珠抬升
        float cast = this.castProgress;
        if (cast > 0.0F && cast < 1.0F) {
            float lift = cast < 0.5F ? cast / 0.5F : 1.0F - (cast - 0.5F) / 0.5F;
            float eased = lift * lift * (3.0F - 2.0F * lift);
            this.rightArm.xRot -= eased * 1.55F;
            this.rightArm.zRot = -eased * 0.25F;
            this.head.xRot -= eased * 0.12F;
            this.body.xRot = -eased * 0.08F;
            this.orb.xRot += eased * 2.6F;
        } else {
            this.body.xRot = 0.0F;
            this.orb.xRot += 0.0F;
        }

        this.staff.xRot = breathe - this.rightArm.xRot * 0.15F;
    }
}
