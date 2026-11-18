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
 * <p>结构分四段：兜帽包裹的骷髅头（颅顶、前突面骨、下颌、两侧颧骨分块拼出骨相）、
 * 窄肩长袍上身、由前后两片与左右侧片组成的袍裙、宽袖长臂；
 * 右手握一根高过头顶的法杖，杆身缠布、顶端分叉，杖顶悬一颗青色魂珠。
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

        // ---- 骷髅头：颅顶 + 前突面骨 + 下颌 + 双侧颧骨，靠分块拼出骨相 ----
        PartDefinition head = root.addOrReplaceChild("head",
                CubeListBuilder.create()
                        // 颅顶与后脑
                        .texOffs(0, 0)
                        .addBox(-3.5F, -8.0F, -3.5F, 7.0F, 6.0F, 7.0F)
                        // 前突的面骨板（眼窝与鼻梁所在的整块）
                        .texOffs(30, 0)
                        .addBox(-3.0F, -4.0F, -4.5F, 6.0F, 5.0F, 1.0F)
                        // 下颌
                        .texOffs(30, 8)
                        .addBox(-2.0F, 1.0F, -4.0F, 4.0F, 1.0F, 1.0F),
                PartPose.offset(0.0F, -14.0F, 0.0F));

        // 左右颧骨突起
        head.addOrReplaceChild("cheek_l",
                CubeListBuilder.create().texOffs(44, 0)
                        .addBox(-3.5F, -1.5F, -4.5F, 1.0F, 2.0F, 1.0F),
                PartPose.ZERO);
        head.addOrReplaceChild("cheek_r",
                CubeListBuilder.create().texOffs(50, 0)
                        .addBox(2.5F, -1.5F, -4.5F, 1.0F, 2.0F, 1.0F),
                PartPose.ZERO);

        // ---- 兜帽：顶盖 + 后垂 + 左右垂边 + 尖顶 ----
        PartDefinition hood = head.addOrReplaceChild("hood",
                CubeListBuilder.create()
                        // 顶盖
                        .texOffs(0, 16)
                        .addBox(-4.5F, -10.0F, -4.5F, 9.0F, 3.0F, 9.0F)
                        // 后垂（罩住后颈）
                        .texOffs(0, 32)
                        .addBox(-4.5F, -7.0F, 2.0F, 9.0F, 8.0F, 3.0F),
                PartPose.ZERO);
        // 左右垂边（向前倾，遮住两侧太阳穴）
        hood.addOrReplaceChild("brim_l",
                CubeListBuilder.create().texOffs(28, 32)
                        .addBox(-5.0F, -8.5F, -4.0F, 1.0F, 7.0F, 6.0F),
                PartPose.ZERO);
        hood.addOrReplaceChild("brim_r",
                CubeListBuilder.create().texOffs(44, 32)
                        .addBox(4.0F, -8.5F, -4.0F, 1.0F, 7.0F, 6.0F),
                PartPose.ZERO);
        // 兜帽尖
        hood.addOrReplaceChild("tip",
                CubeListBuilder.create().texOffs(60, 32)
                        .addBox(-1.5F, -13.0F, -1.5F, 3.0F, 4.0F, 3.0F),
                PartPose.ZERO);

        // ---- 长袍上身 ----
        PartDefinition body = root.addOrReplaceChild("body",
                CubeListBuilder.create().texOffs(0, 48)
                        .addBox(-6.0F, -12.0F, -3.5F, 12.0F, 18.0F, 7.0F),
                PartPose.offset(0.0F, 6.0F, 0.0F));

        body.addOrReplaceChild("clasp",
                CubeListBuilder.create().texOffs(40, 48)
                        .addBox(-1.5F, -10.0F, -4.0F, 3.0F, 3.0F, 1.0F),
                PartPose.ZERO);
        body.addOrReplaceChild("collar",
                CubeListBuilder.create().texOffs(52, 48)
                        .addBox(-5.0F, -13.0F, 3.0F, 10.0F, 6.0F, 1.0F),
                PartPose.ZERO);

        // ---- 袍裙：前后两片 + 左右侧片，分体后能各自摆动 ----
        PartDefinition robe = root.addOrReplaceChild("robe",
                CubeListBuilder.create()
                        // 前片
                        .texOffs(0, 78)
                        .addBox(-6.0F, 0.0F, -5.0F, 12.0F, 16.0F, 1.0F)
                        // 后片
                        .texOffs(28, 78)
                        .addBox(-6.0F, 0.0F, 4.0F, 12.0F, 16.0F, 1.0F)
                        // 左侧片
                        .texOffs(56, 78)
                        .addBox(-7.0F, 0.0F, -4.0F, 1.0F, 16.0F, 8.0F)
                        // 右侧片
                        .texOffs(78, 78)
                        .addBox(6.0F, 0.0F, -4.0F, 1.0F, 16.0F, 8.0F),
                PartPose.offset(0.0F, 6.0F, 0.0F));
        // 前片下缘的破口
        robe.addOrReplaceChild("tatter",
                CubeListBuilder.create().texOffs(100, 78)
                        .addBox(-2.0F, 15.0F, -5.5F, 4.0F, 2.0F, 1.0F),
                PartPose.ZERO);

        // ---- 双臂与宽袖 ----
        PartDefinition rightArm = root.addOrReplaceChild("right_arm",
                CubeListBuilder.create().texOffs(56, 0)
                        .addBox(-9.5F, -11.0F, -2.0F, 4.0F, 22.0F, 4.0F)
                        .texOffs(56, 104)
                        .addBox(-10.5F, -11.5F, -2.5F, 6.0F, 9.0F, 5.0F),
                PartPose.offset(0.0F, -8.0F, 0.0F));

        root.addOrReplaceChild("left_arm",
                CubeListBuilder.create().texOffs(76, 0)
                        .addBox(5.5F, -11.0F, -2.0F, 4.0F, 22.0F, 4.0F)
                        .texOffs(80, 104)
                        .addBox(4.5F, -11.5F, -2.5F, 6.0F, 9.0F, 5.0F),
                PartPose.offset(0.0F, -8.0F, 0.0F));

        // ---- 法杖：杆身 + 缠布 + 顶端分叉 + 魂珠 ----
        PartDefinition staff = rightArm.addOrReplaceChild("staff",
                CubeListBuilder.create().texOffs(96, 0)
                        .addBox(-9.0F, 8.0F, -1.0F, 2.0F, 34.0F, 2.0F)
                        // 握持处的缠布
                        .texOffs(108, 0)
                        .addBox(-9.5F, 20.0F, -1.5F, 3.0F, 6.0F, 3.0F),
                PartPose.ZERO);

        // 杖顶横枝
        staff.addOrReplaceChild("staff_crown",
                CubeListBuilder.create()
                        .texOffs(24, 104)
                        .addBox(-11.0F, 6.0F, -1.0F, 6.0F, 2.0F, 2.0F)
                        // 分叉小枝
                        .texOffs(44, 104)
                        .addBox(-12.0F, 3.0F, -1.0F, 2.0F, 4.0F, 2.0F),
                PartPose.ZERO);

        staff.addOrReplaceChild("orb",
                CubeListBuilder.create().texOffs(0, 104)
                        .addBox(-10.0F, 2.5F, -2.5F, 5.0F, 5.0F, 5.0F),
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

        // 袍裙分片各自摆动：前后片随行进前后倾，侧片随步幅左右张合
        float swing = limbSwingAmount;
        this.robe.xRot = Mth.cos(limbSwing * 0.6F) * 0.08F * swing;

        this.rightArm.xRot = Mth.cos(limbSwing * 0.5F) * 0.05F * swing;
        this.leftArm.xRot = -Mth.cos(limbSwing * 0.5F) * 0.05F * swing;

        // 待机呼吸
        float breathe = Mth.sin(ageInTicks * 0.09F) * 0.03F;

        // 施法：右臂抬到前上方，法杖前送，魂珠旋转加快
        float cast = this.castProgress;
        if (cast > 0.0F && cast < 1.0F) {
            float lift = cast < 0.5F ? cast / 0.5F : 1.0F - (cast - 0.5F) / 0.5F;
            float eased = lift * lift * (3.0F - 2.0F * lift);
            this.rightArm.xRot -= eased * 1.55F;
            this.rightArm.zRot = -eased * 0.25F;
            this.head.xRot -= eased * 0.12F;
            this.body.xRot = -eased * 0.08F;
            this.orb.yRot += eased * 2.6F;
        } else {
            this.body.xRot = 0.0F;
        }

        this.staff.xRot = breathe - this.rightArm.xRot * 0.15F;
    }
}
