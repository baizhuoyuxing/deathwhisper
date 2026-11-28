package com.lrpe.deathwhisper.client.model;

import com.lrpe.deathwhisper.undead.SkeletalPterosaur;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * 骸骨翼龙模型：由 Blockbench 工程 {@code Desktop\亡语\pterosaur} 的
 * {@code pterosaur.geo.min.json} 逐块转换而来（23 骨骼 / 128 立方体 / 128x128 贴图）。
 *
 * <p>坐标换算：{@code x=ox-px}、{@code y=-(oy+sy-py)}、{@code z=oz-pz}，
 * 即把 Bedrock「y 向上」翻成 Java 的「y 向下」，根骨骼偏移用 {@code 24-py}。
 *
 * <p>姿态常量不是手抄的，而是直接从作者导出的动画关键帧取值：
 * idle t=0（站立折翼）、fly t=0.3（展翼平飞）、attack_air t=0.5（叼抓展翼）、
 * attack t=0.4（俯身啄击）。运行时在四者之间插值，并叠加扇翼正弦与走路摆腿。
 */
public class SkeletalPterosaurModel extends HierarchicalModel<SkeletalPterosaur> {

    private static final float DEG = Mth.DEG_TO_RAD;

    private final ModelPart root;
    private final ModelPart chest;
    private final ModelPart pelvis;
    private final ModelPart tail;
    private final ModelPart neck1;
    private final ModelPart neck2;
    private final ModelPart neck3;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart wingArmL;
    private final ModelPart wingForeL;
    private final ModelPart wingHandL;
    private final ModelPart wingFingerL;
    private final ModelPart wingArmR;
    private final ModelPart wingForeR;
    private final ModelPart wingHandR;
    private final ModelPart wingFingerR;
    private final ModelPart legThighL;
    private final ModelPart legShinL;
    private final ModelPart legFootL;
    private final ModelPart legThighR;
    private final ModelPart legShinR;
    private final ModelPart legFootR;

    /** 姿态数组的行顺序，与 {@link #poseParts} 一一对应。 */
    private static final float[][] POSE_IDLE = {
            {0F, 0F, 0F},
            {1.2F, 0F, 0F},
            {0F, 0F, 0F},
            {-1.01F, 0F, 0F},
            {0F, 0F, 0F},
            {0F, 0F, 0F},
            {0F, 0F, 0F},
            {0F, 0F, 0F},
            {0F, 0F, 0F},
            {0F, -2.81F, -76.69F},
            {0F, 2.19F, -207.06F},
            {30.31F, 0F, -54.37F},
            {0F, -1.56F, 193.63F},
            {0F, 2.81F, 76.69F},
            {0F, -2.19F, 207.06F},
            {30.31F, 0F, 54.38F},
            {0F, 1.56F, -193.62F},
            {0F, 0F, 0F},
            {0F, 0F, 0F},
            {0F, 0F, 0F},
            {0F, 0F, 0F},
            {0F, 0F, 0F},
            {0F, 0F, 0F},
    };

    private static final float[][] POSE_FLY = {
            {0F, 0F, 0F},
            {-1.5F, 0F, 1.5F},
            {1F, 0F, -1.5F},
            {-2F, 0F, 0F},
            {8F, 0F, 1.5F},
            {8F, 0F, -1.5F},
            {6F, 1F, 0F},
            {-26F, -1.5F, 0F},
            {0F, 0F, 0F},
            {-8F, 0F, 0F},
            {0F, 0F, 0F},
            {-37.42F, 0F, -2.74F},
            {-2.43F, 0F, -7.28F},
            {-8F, 0F, 0F},
            {0F, 0F, 0F},
            {-37.42F, 0F, 2.74F},
            {-2.43F, 0F, 7.28F},
            {-72F, 0F, 2F},
            {170F, 0F, 0F},
            {50F, 0F, 0F},
            {-72F, 0F, -2F},
            {170F, 0F, 0F},
            {50F, 0F, 0F},
    };

    private static final float[][] POSE_GRAB = {
            {0F, 0F, 0F},
            {41.1F, 0F, 0F},
            {-6.9F, 0F, 0F},
            {-8.9F, -4F, 0F},
            {19.81F, 0F, 0F},
            {17.35F, 0F, 0F},
            {12.9F, 0F, 0F},
            {12.45F, 0F, 0F},
            {5.81F, 0F, 0F},
            {-13F, 0F, 50F},
            {5F, 0F, 12F},
            {-37.64F, 0F, 21.1F},
            {-1.8F, 0F, -5.3F},
            {-13F, 0F, -50F},
            {5F, 0F, -12F},
            {-37.64F, 0F, -21.1F},
            {-1.8F, 0F, 5.3F},
            {-65.1F, 0F, 2F},
            {178.9F, 0F, 0F},
            {43.1F, 0F, 0F},
            {-65.1F, 0F, -2F},
            {178.9F, 0F, 0F},
            {43.1F, 0F, 0F},
    };

    private static final float[][] POSE_STRIKE = {
            {0F, 0F, 0F},
            {27.05F, 0F, 0F},
            {13.52F, 0F, 0F},
            {-3.8F, -3.97F, 0F},
            {17.27F, 0F, 0F},
            {17.27F, 0F, 0F},
            {17.27F, 0F, 0F},
            {28.8F, 0F, 0F},
            {39.16F, 0F, 0F},
            {0F, -0.06F, -75.94F},
            {0F, -0.06F, -208.06F},
            {32.06F, 0F, -54.62F},
            {0F, -0.06F, 192.88F},
            {0F, 0.06F, 75.94F},
            {0F, 0.06F, 208.06F},
            {32.06F, 0F, 54.63F},
            {0F, 0.06F, -192.87F},
            {-15.72F, 0F, 2F},
            {23.58F, 0F, 0F},
            {-9.83F, 0F, 0F},
            {-15.72F, 0F, -2F},
            {23.58F, 0F, 0F},
            {-9.83F, 0F, 0F},
    };

    private final ModelPart[] poseParts;

    /** 平滑后的飞行幅度 0..1，避免起飞/落地瞬间姿势硬切。 */
    private float flyBlend;

    /** 平滑后的叼抓幅度 0..1。 */
    private float grabBlend;

    /** 渲染器每帧写入的插值啄击进度；<0 时退回 20Hz 实体进度。 */
    public float renderStrikeProgress = -1.0F;

    public SkeletalPterosaurModel(ModelPart root) {
        this.root = root;
        this.chest = this.root.getChild("chest");
        this.pelvis = this.root.getChild("chest").getChild("pelvis");
        this.tail = this.root.getChild("chest").getChild("pelvis").getChild("tail");
        this.neck1 = this.root.getChild("chest").getChild("neck_1");
        this.neck2 = this.root.getChild("chest").getChild("neck_1").getChild("neck_2");
        this.neck3 = this.root.getChild("chest").getChild("neck_1").getChild("neck_2").getChild("neck_3");
        this.head = this.root.getChild("chest").getChild("neck_1").getChild("neck_2").getChild("neck_3").getChild("head");
        this.jaw = this.root.getChild("chest").getChild("neck_1").getChild("neck_2").getChild("neck_3").getChild("head").getChild("jaw");
        this.wingArmL = this.root.getChild("chest").getChild("wing_arm_l");
        this.wingForeL = this.root.getChild("chest").getChild("wing_arm_l").getChild("wing_fore_l");
        this.wingHandL = this.root.getChild("chest").getChild("wing_arm_l").getChild("wing_fore_l").getChild("wing_hand_l");
        this.wingFingerL = this.root.getChild("chest").getChild("wing_arm_l").getChild("wing_fore_l").getChild("wing_finger_l");
        this.wingArmR = this.root.getChild("chest").getChild("wing_arm_r");
        this.wingForeR = this.root.getChild("chest").getChild("wing_arm_r").getChild("wing_fore_r");
        this.wingHandR = this.root.getChild("chest").getChild("wing_arm_r").getChild("wing_fore_r").getChild("wing_hand_r");
        this.wingFingerR = this.root.getChild("chest").getChild("wing_arm_r").getChild("wing_fore_r").getChild("wing_finger_r");
        this.legThighL = this.root.getChild("chest").getChild("pelvis").getChild("leg_thigh_l");
        this.legShinL = this.root.getChild("chest").getChild("pelvis").getChild("leg_thigh_l").getChild("leg_shin_l");
        this.legFootL = this.root.getChild("chest").getChild("pelvis").getChild("leg_thigh_l").getChild("leg_shin_l").getChild("leg_foot_l");
        this.legThighR = this.root.getChild("chest").getChild("pelvis").getChild("leg_thigh_r");
        this.legShinR = this.root.getChild("chest").getChild("pelvis").getChild("leg_thigh_r").getChild("leg_shin_r");
        this.legFootR = this.root.getChild("chest").getChild("pelvis").getChild("leg_thigh_r").getChild("leg_shin_r").getChild("leg_foot_r");

        this.poseParts = new ModelPart[] { this.root, this.chest, this.pelvis, this.tail, this.neck1, this.neck2, this.neck3, this.head, this.jaw, this.wingArmL, this.wingForeL, this.wingHandL, this.wingFingerL, this.wingArmR, this.wingForeR, this.wingHandR, this.wingFingerR, this.legThighL, this.legShinL, this.legFootL, this.legThighR, this.legShinR, this.legFootR };
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition chest = mesh.getRoot().addOrReplaceChild("chest",
                CubeListBuilder.create()
                .texOffs(0, 0)
                .addBox(-4F, 2F, -7F, 8F, 6F, 7F)
                .texOffs(30, 0)
                .addBox(-4F, 3F, -1F, 8F, 5F, 6F)
                .texOffs(58, 0)
                .addBox(-8F, -5F, -4F, 3F, 5F, 4F)
                .texOffs(58, 0)
                .addBox(5F, -5F, -4F, 3F, 5F, 4F)
                .texOffs(72, 0)
                .addBox(-3F, -6F, -6F, 6F, 3F, 3F)
                .texOffs(90, 0)
                .addBox(-4F, -4F, -3F, 8F, 1F, 3F)
                .texOffs(112, 0)
                .addBox(-5F, -3F, -3F, 1F, 6F, 3F)
                .texOffs(112, 0)
                .addBox(4F, -3F, -3F, 1F, 6F, 3F)
                .texOffs(90, 4)
                .addBox(-4F, -4F, 0F, 8F, 1F, 3F)
                .texOffs(120, 0)
                .addBox(-5F, -3F, 0F, 1F, 6F, 3F)
                .texOffs(120, 0)
                .addBox(4F, -3F, 0F, 1F, 6F, 3F)
                .texOffs(72, 8)
                .addBox(-4F, -4F, 3F, 8F, 1F, 3F)
                .texOffs(94, 8)
                .addBox(-5F, -3F, 3F, 1F, 6F, 3F)
                .texOffs(94, 8)
                .addBox(4F, -3F, 3F, 1F, 6F, 3F)
                .texOffs(102, 8)
                .addBox(-1F, -7F, -2F, 2F, 3F, 2F)
                .texOffs(58, 9)
                .addBox(-1F, -7F, 1F, 2F, 3F, 2F)
                .texOffs(66, 9)
                .addBox(-1F, -7F, 4F, 2F, 3F, 1F)
                .texOffs(110, 9)
                .addBox(-1F, -2F, -1F, 2F, 3F, 3F)
                .texOffs(30, 11)
                .addBox(-2F, -1F, 0F, 4F, 1F, 1F),
                // geo root 被生成器跳过：顶层骨骼需用 24-pivotY 落到 Java 地面基准。
                // chest pivotY=14 => +10（旧值 -14 把整个模型抬高了 24px/1.5 格）。
                PartPose.offset(0F, 10F, 0F));
            PartDefinition pelvis = chest.addOrReplaceChild("pelvis",
                    CubeListBuilder.create()
                    .texOffs(0, 13)
                    .addBox(-5F, -3F, -2F, 10F, 6F, 5F)
                    .texOffs(40, 11)
                    .addBox(-6F, -5F, -2F, 3F, 4F, 4F)
                    .texOffs(40, 11)
                    .addBox(3F, -5F, -2F, 3F, 4F, 4F)
                    .texOffs(72, 12)
                    .addBox(-2F, -2F, 2F, 4F, 3F, 3F),
                    PartPose.offset(0F, 0F, 6F));
                PartDefinition tail = pelvis.addOrReplaceChild("tail",
                        CubeListBuilder.create()
                        .texOffs(54, 14)
                        .addBox(-2F, -2F, -1F, 4F, 3F, 4F)
                        .texOffs(30, 13)
                        .addBox(-1F, -1F, 2F, 2F, 3F, 3F)
                        .texOffs(120, 9)
                        .addBox(-1F, 2F, 3F, 2F, 3F, 2F)
                        .texOffs(86, 12)
                        .addBox(-1F, -4F, 2F, 2F, 6F, 1F)
                        .texOffs(102, 13)
                        .addBox(-1F, -3F, 4F, 2F, 5F, 1F),
                        PartPose.offset(0F, 1F, 3F));
                PartDefinition legThighL = pelvis.addOrReplaceChild("leg_thigh_l",
                        CubeListBuilder.create()
                        .texOffs(98, 59)
                        .addBox(-2F, -1F, -3F, 4F, 6F, 6F),
                        PartPose.offset(-6F, 1F, 0F));
                    PartDefinition legShinL = legThighL.addOrReplaceChild("leg_shin_l",
                            CubeListBuilder.create()
                            .texOffs(50, 58)
                            .addBox(-2F, -1F, -3F, 3F, 6F, 4F),
                            PartPose.offset(0F, 4F, 2F));
                        PartDefinition legFootL = legShinL.addOrReplaceChild("leg_foot_l",
                                CubeListBuilder.create()
                                .texOffs(20, 59)
                                .addBox(-2F, -1F, -2F, 3F, 3F, 3F)
                                .texOffs(0, 60)
                                .addBox(-2F, 2F, -6F, 3F, 2F, 6F),
                                PartPose.offset(0F, 5F, -2F));
                PartDefinition legThighR = pelvis.addOrReplaceChild("leg_thigh_r",
                        CubeListBuilder.create()
                        .texOffs(98, 59)
                        .addBox(-2F, -1F, -3F, 4F, 6F, 6F),
                        PartPose.offset(6F, 1F, 0F));
                    PartDefinition legShinR = legThighR.addOrReplaceChild("leg_shin_r",
                            CubeListBuilder.create()
                            .texOffs(50, 58)
                            .addBox(-1F, -1F, -3F, 3F, 6F, 4F),
                            PartPose.offset(0F, 4F, 2F));
                        PartDefinition legFootR = legShinR.addOrReplaceChild("leg_foot_r",
                                CubeListBuilder.create()
                                .texOffs(20, 59)
                                .addBox(-1F, -1F, -2F, 3F, 3F, 3F)
                                .texOffs(32, 61)
                                .addBox(-1F, 2F, -6F, 3F, 2F, 6F),
                                PartPose.offset(0F, 5F, -2F));
            PartDefinition neck1 = chest.addOrReplaceChild("neck_1",
                    CubeListBuilder.create()
                    .texOffs(108, 15)
                    .addBox(-3F, -3F, -2F, 6F, 4F, 3F)
                    .texOffs(108, 15)
                    .addBox(-3F, -6F, -3F, 6F, 4F, 3F)
                    .texOffs(92, 17)
                    .addBox(-1F, -5F, -1F, 2F, 2F, 1F)
                    .texOffs(70, 18)
                    .addBox(-1F, -8F, -2F, 2F, 2F, 1F),
                    PartPose.offset(0F, -6F, -5F));
                PartDefinition neck2 = neck1.addOrReplaceChild("neck_2",
                        CubeListBuilder.create()
                        .texOffs(30, 19)
                        .addBox(-2F, -4F, -3F, 4F, 4F, 3F)
                        .texOffs(30, 19)
                        .addBox(-2F, -6F, -5F, 4F, 4F, 3F)
                        .texOffs(76, 18)
                        .addBox(-1F, -6F, -2F, 2F, 2F, 1F)
                        .texOffs(44, 19)
                        .addBox(-1F, -8F, -4F, 2F, 2F, 1F),
                        PartPose.offset(0F, -5F, -2F));
                    PartDefinition neck3 = neck2.addOrReplaceChild("neck_3",
                            CubeListBuilder.create()
                            .texOffs(30, 19)
                            .addBox(-2F, -2F, -4F, 4F, 4F, 3F)
                            .texOffs(30, 19)
                            .addBox(-2F, -3F, -6F, 4F, 4F, 3F)
                            .texOffs(82, 19)
                            .addBox(-1F, -4F, -3F, 2F, 2F, 1F)
                            .texOffs(98, 19)
                            .addBox(-1F, -5F, -5F, 2F, 2F, 1F),
                            PartPose.offset(0F, -5F, -3F));
                        PartDefinition head = neck3.addOrReplaceChild("head",
                                CubeListBuilder.create()
                                .texOffs(50, 21)
                                .addBox(-3F, -3F, -7F, 6F, 5F, 7F)
                                .texOffs(76, 22)
                                .addBox(-2F, -4F, -5F, 4F, 2F, 4F)
                                .texOffs(92, 22)
                                .addBox(-4F, 0F, -6F, 1F, 3F, 4F)
                                .texOffs(92, 22)
                                .addBox(3F, 0F, -6F, 1F, 3F, 4F)
                                .texOffs(102, 22)
                                .addBox(-1F, 2F, -6F, 2F, 2F, 3F)
                                .texOffs(112, 22)
                                .addBox(-2F, -1F, -10F, 4F, 3F, 3F)
                                .texOffs(0, 24)
                                .addBox(-2F, 0F, -13F, 4F, 2F, 3F)
                                .texOffs(14, 24)
                                .addBox(-1F, 1F, -15F, 2F, 1F, 2F)
                                .texOffs(22, 26)
                                .addBox(-1F, -4F, -1F, 2F, 3F, 5F)
                                .texOffs(36, 26)
                                .addBox(-1F, -3F, 3F, 2F, 2F, 4F)
                                .texOffs(76, 28)
                                .addBox(-1F, -2F, 6F, 2F, 2F, 4F),
                                PartPose.offset(0F, -1F, -4F));
                            PartDefinition jaw = head.addOrReplaceChild("jaw",
                                    CubeListBuilder.create()
                                    .texOffs(102, 28)
                                    .addBox(-2F, -1F, -5F, 4F, 3F, 6F)
                                    .texOffs(0, 29)
                                    .addBox(-2F, -1F, -8F, 4F, 2F, 3F)
                                    .texOffs(14, 27)
                                    .addBox(-1F, -1F, -10F, 2F, 2F, 2F),
                                    PartPose.offset(0F, 3F, -5F));
            PartDefinition wingArmL = chest.addOrReplaceChild("wing_arm_l",
                    CubeListBuilder.create()
                    .texOffs(36, 33)
                    .addBox(-9F, -2F, -1F, 10F, 4F, 5F)
                    .texOffs(88, 29)
                    .addBox(-11F, -2F, 1F, 3F, 3F, 4F)
                    .texOffs(0, 34)
                    .addBox(-9F, -2F, 0F, 9F, 2F, 6F)
                    .texOffs(66, 36)
                    .addBox(-9F, -2F, 8F, 9F, 2F, 4F)
                    .texOffs(92, 37)
                    .addBox(-9F, -2F, 14F, 9F, 2F, 2F)
                    .texOffs(92, 41)
                    .addBox(-9F, -2F, -6F, 9F, 2F, 2F)
                    .texOffs(0, 42)
                    .addBox(-9F, -2F, -3F, 9F, 2F, 3F),
                    PartPose.offset(-7F, -4F, -2F));
                PartDefinition wingForeL = wingArmL.addOrReplaceChild("wing_fore_l",
                        CubeListBuilder.create()
                        .texOffs(24, 42)
                        .addBox(-9F, -1F, -1F, 9F, 4F, 4F)
                        .texOffs(50, 42)
                        .addBox(-9F, -1F, 0F, 9F, 2F, 4F)
                        .texOffs(76, 45)
                        .addBox(-9F, -1F, 6F, 9F, 2F, 3F)
                        .texOffs(100, 45)
                        .addBox(-9F, -1F, 10F, 9F, 2F, 2F)
                        .texOffs(0, 47)
                        .addBox(-9F, -1F, -6F, 9F, 2F, 2F)
                        .texOffs(50, 48)
                        .addBox(-9F, -1F, -3F, 9F, 2F, 3F),
                        PartPose.offset(-9F, -1F, 2F));
                    PartDefinition wingHandL = wingForeL.addOrReplaceChild("wing_hand_l",
                            CubeListBuilder.create()
                            .texOffs(100, 49)
                            .addBox(-2F, 4F, -3F, 2F, 2F, 4F)
                            .texOffs(112, 49)
                            .addBox(-2F, 4F, -7F, 2F, 2F, 4F)
                            .texOffs(22, 50)
                            .addBox(-2F, 6F, -5F, 2F, 2F, 4F)
                            .texOffs(22, 50)
                            .addBox(0F, 7F, -6F, 2F, 2F, 4F)
                            .texOffs(22, 50)
                            .addBox(2F, 8F, -7F, 2F, 2F, 4F)
                            .texOffs(34, 50)
                            .addBox(-2F, 8F, -5F, 2F, 2F, 2F)
                            .texOffs(34, 50)
                            .addBox(0F, 9F, -6F, 2F, 2F, 2F)
                            .texOffs(34, 50)
                            .addBox(2F, 10F, -7F, 2F, 2F, 2F)
                            .texOffs(124, 28)
                            .addBox(-2F, 10F, -5F, 1F, 2F, 1F)
                            .texOffs(124, 28)
                            .addBox(0F, 11F, -6F, 1F, 2F, 1F)
                            .texOffs(124, 28)
                            .addBox(2F, 12F, -7F, 1F, 2F, 1F),
                            PartPose.offset(-9F, -1F, 3F));
                    PartDefinition wingFingerL = wingForeL.addOrReplaceChild("wing_finger_l",
                            CubeListBuilder.create()
                            .texOffs(74, 50)
                            .addBox(-9F, -1F, -1F, 9F, 4F, 3F)
                            .texOffs(0, 51)
                            .addBox(-11F, 0F, 1F, 2F, 2F, 3F)
                            .texOffs(10, 51)
                            .addBox(-13F, 0F, 2F, 2F, 2F, 3F)
                            .texOffs(42, 50)
                            .addBox(-15F, 1F, 4F, 2F, 1F, 2F)
                            .texOffs(42, 50)
                            .addBox(-17F, 1F, 5F, 2F, 1F, 2F)
                            .texOffs(42, 53)
                            .addBox(-9F, 0F, 0F, 9F, 2F, 3F)
                            .texOffs(98, 55)
                            .addBox(-9F, 0F, 5F, 9F, 2F, 2F)
                            .texOffs(0, 56)
                            .addBox(-17F, 0F, 1F, 8F, 2F, 2F)
                            .texOffs(20, 56)
                            .addBox(-17F, 0F, 4F, 8F, 2F, 1F),
                            PartPose.offset(-9F, -1F, 3F));
            PartDefinition wingArmR = chest.addOrReplaceChild("wing_arm_r",
                    CubeListBuilder.create()
                    .texOffs(36, 33)
                    .addBox(-1F, -2F, -1F, 10F, 4F, 5F)
                    .texOffs(88, 29)
                    .addBox(8F, -2F, 1F, 3F, 3F, 4F)
                    .texOffs(0, 34)
                    .addBox(0F, -2F, 0F, 9F, 2F, 6F)
                    .texOffs(66, 36)
                    .addBox(0F, -2F, 8F, 9F, 2F, 4F)
                    .texOffs(92, 37)
                    .addBox(0F, -2F, 14F, 9F, 2F, 2F)
                    .texOffs(92, 41)
                    .addBox(0F, -2F, -6F, 9F, 2F, 2F)
                    .texOffs(0, 42)
                    .addBox(0F, -2F, -3F, 9F, 2F, 3F),
                    PartPose.offset(7F, -4F, -2F));
                PartDefinition wingForeR = wingArmR.addOrReplaceChild("wing_fore_r",
                        CubeListBuilder.create()
                        .texOffs(24, 42)
                        .addBox(0F, -1F, -1F, 9F, 4F, 4F)
                        .texOffs(50, 42)
                        .addBox(0F, -1F, 0F, 9F, 2F, 4F)
                        .texOffs(76, 45)
                        .addBox(0F, -1F, 6F, 9F, 2F, 3F)
                        .texOffs(100, 45)
                        .addBox(0F, -1F, 10F, 9F, 2F, 2F)
                        .texOffs(0, 47)
                        .addBox(0F, -1F, -6F, 9F, 2F, 2F)
                        .texOffs(50, 48)
                        .addBox(0F, -1F, -3F, 9F, 2F, 3F),
                        PartPose.offset(9F, -1F, 2F));
                    PartDefinition wingHandR = wingForeR.addOrReplaceChild("wing_hand_r",
                            CubeListBuilder.create()
                            .texOffs(100, 49)
                            .addBox(0F, 4F, -3F, 2F, 2F, 4F)
                            .texOffs(112, 49)
                            .addBox(0F, 4F, -7F, 2F, 2F, 4F)
                            .texOffs(22, 50)
                            .addBox(0F, 6F, -5F, 2F, 2F, 4F)
                            .texOffs(66, 57)
                            .addBox(-2F, 7F, -6F, 2F, 2F, 4F)
                            .texOffs(78, 57)
                            .addBox(-4F, 8F, -7F, 2F, 2F, 4F)
                            .texOffs(34, 50)
                            .addBox(0F, 8F, -5F, 2F, 2F, 2F)
                            .texOffs(120, 55)
                            .addBox(-2F, 9F, -6F, 2F, 2F, 2F)
                            .texOffs(90, 57)
                            .addBox(-4F, 10F, -7F, 2F, 2F, 2F)
                            .texOffs(124, 28)
                            .addBox(1F, 10F, -5F, 1F, 2F, 1F)
                            .texOffs(38, 54)
                            .addBox(-1F, 11F, -6F, 1F, 2F, 1F)
                            .texOffs(38, 57)
                            .addBox(-3F, 12F, -7F, 1F, 2F, 1F),
                            PartPose.offset(9F, -1F, 3F));
                    PartDefinition wingFingerR = wingForeR.addOrReplaceChild("wing_finger_r",
                            CubeListBuilder.create()
                            .texOffs(74, 50)
                            .addBox(0F, -1F, -1F, 9F, 4F, 3F)
                            .texOffs(0, 51)
                            .addBox(9F, 0F, 1F, 2F, 2F, 3F)
                            .texOffs(10, 51)
                            .addBox(11F, 0F, 2F, 2F, 2F, 3F)
                            .texOffs(42, 50)
                            .addBox(13F, 1F, 4F, 2F, 1F, 2F)
                            .texOffs(42, 58)
                            .addBox(15F, 1F, 5F, 2F, 1F, 2F)
                            .texOffs(42, 53)
                            .addBox(0F, 0F, 0F, 9F, 2F, 3F)
                            .texOffs(98, 55)
                            .addBox(0F, 0F, 5F, 9F, 2F, 2F)
                            .texOffs(0, 56)
                            .addBox(9F, 0F, 1F, 8F, 2F, 2F)
                            .texOffs(20, 56)
                            .addBox(9F, 0F, 4F, 8F, 2F, 1F),
                            PartPose.offset(9F, -1F, 3F));

        return LayerDefinition.create(mesh, 128, 128);
    }

    @Override
    public void setupAnim(SkeletalPterosaur entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        float flyTarget = entity.getFlightBlend();
        float grabTarget = entity.isGrabbing() ? 1.0F : 0.0F;
        this.flyBlend += (flyTarget - this.flyBlend) * 0.25F;
        this.grabBlend += (grabTarget - this.grabBlend) * 0.35F;

        // 1) 站姿 → 平飞
        applyPose(POSE_IDLE);
        if (this.flyBlend > 0.001F) {
            blendTo(POSE_FLY, this.flyBlend);
        }

        // 2) 叼抓姿态覆盖（展翼、俯身、张口）
        if (this.grabBlend > 0.001F) {
            blendTo(POSE_GRAB, this.grabBlend);
        }

        // 3) 扇翼：飞行时翼臂与翼前段反向摆动
        float wave = Mth.sin(ageInTicks * 0.85F);
        float air = this.flyBlend;
        // 振翅—滑翔循环：约 6 秒一轮，猛扇一阵后收力滑翔，避免匀速摆动的机械感
        float glide = 0.5F + 0.5F * Mth.sin(ageInTicks * 0.17F);
        float amp = 0.28F + 0.72F * glide;
        float fold = 20.0F * wave * air * amp;
        float foreFold = 12.0F * Mth.sin(ageInTicks * 0.85F + 0.4F) * air * amp;
        wingArmL.zRot += fold * DEG;
        wingArmR.zRot -= fold * DEG;
        wingArmL.xRot += 6.0F * wave * air * DEG;
        wingArmR.xRot += 6.0F * wave * air * DEG;
        wingForeL.zRot += foreFold * DEG;
        wingForeR.zRot -= foreFold * DEG;

        // 滑翔时翼面更展、胸腔随呼吸上下起伏、尾巴轻摆
        float spread = (1.0F - glide) * 18.0F * air;
        wingArmL.zRot -= spread * DEG;
        wingArmR.zRot += spread * DEG;
        chest.xRot += Mth.sin(ageInTicks * 0.22F) * 0.02F * air;
        tail.yRot += Mth.sin(ageInTicks * 0.35F) * 0.09F * air;

        // 4) 走路摆腿（落地栖息时才有）。直接给水平速度时原版 limbSwing 可能不更新，
        //    这里在踱步状态下用年龄补一段正弦摆腿，保证 walk 姿态真的看得见。
        float ground = 1.0F - Math.max(this.flyBlend, this.grabBlend);
        float swing = Mth.sin(limbSwing * 0.55F) * 0.55F * limbSwingAmount * ground;
        if (entity.isShuffling()) {
            swing += Mth.sin(ageInTicks * 0.55F) * 0.5F * ground;
        }
        legThighL.xRot += swing;
        legThighR.xRot -= swing;
        legShinL.xRot -= swing * 0.6F;
        legShinR.xRot += swing * 0.6F;

        // 5) 俯身啄击（优先使用渲染端帧间插值进度）
        float strike = this.renderStrikeProgress >= 0.0F
                ? this.renderStrikeProgress : entity.getStrikeProgress();
        if (strike > 0.0F) {
            float curve = Mth.sin(strike * (float) Math.PI);
            blendTo(POSE_STRIKE, curve);
            jaw.xRot += 26.0F * curve * DEG;
        }

        // 6) 视线：只用头颈，幅度收着点，避免整条脖子甩
        head.yRot += netHeadYaw * DEG * 0.6F;
        head.xRot += headPitch * DEG * 0.28F;
        neck2.yRot += netHeadYaw * DEG * 0.22F;
        neck3.yRot += netHeadYaw * DEG * 0.22F;
    }

    private void applyPose(float[][] pose) {
        for (int i = 0; i < this.poseParts.length; i++) {
            ModelPart part = this.poseParts[i];
            float[] p = pose[i];
            part.xRot = p[0] * DEG;
            part.yRot = p[1] * DEG;
            part.zRot = p[2] * DEG;
        }
    }

    private void blendTo(float[][] pose, float t) {
        for (int i = 0; i < this.poseParts.length; i++) {
            ModelPart part = this.poseParts[i];
            float[] p = pose[i];
            part.xRot = Mth.lerp(t, part.xRot, p[0] * DEG);
            part.yRot = Mth.lerp(t, part.yRot, p[1] * DEG);
            part.zRot = Mth.lerp(t, part.zRot, p[2] * DEG);
        }
    }
}
