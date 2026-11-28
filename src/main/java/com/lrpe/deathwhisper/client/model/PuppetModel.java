package com.lrpe.deathwhisper.client.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.lrpe.deathwhisper.invasion.UndeadPuppet;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 亡灵傀儡新模型：由桌面 `亡语/puppet` 的 Bedrock geo 转换（21 骨 / 106 立方体 / 256x256）。
 *
 * <p>模型原始高度 84px（5.25 格），渲染器按当前亡灵傀儡碰撞箱整体缩放到约 2 格。
 * 初始姿态取作者 idle 动画第 0 帧；走路用原版 limbSwing 叠加，攻击由渲染器每帧写入的
 * {@link #swingProgress} 驱动。
 */
public class PuppetModel extends HierarchicalModel<UndeadPuppet> {

    private static final float DEG = Mth.DEG_TO_RAD;
    private static final String ANIMATION_RESOURCE =
            "/assets/deathwhisper/animations/puppet.animation.json";

    private static final Map<String, Clip> CLIPS = loadClips();

    private static final class KeyFrame {
        final float time;
        final float[] value;

        KeyFrame(float time, float[] value) {
            this.time = time;
            this.value = value;
        }
    }

    private static final class Channel {
        final List<KeyFrame> rotation = new ArrayList<>();
        final List<KeyFrame> position = new ArrayList<>();
    }

    private static final class Clip {
        float length;
        boolean loop;
        final Map<String, Channel> bones = new HashMap<>();
    }

    private final ModelPart root;
    private final ModelPart pelvis;
    private final ModelPart chest;
    private final ModelPart core;
    private final ModelPart head;
    private final ModelPart nose;
    private final ModelPart collar;
    private final ModelPart rod;
    private final ModelPart armL;
    private final ModelPart forearmL;
    private final ModelPart fistL;
    private final ModelPart armR;
    private final ModelPart forearmR;
    private final ModelPart fistR;
    private final ModelPart legL;
    private final ModelPart shinL;
    private final ModelPart footL;
    private final ModelPart legR;
    private final ModelPart shinR;
    private final ModelPart footR;
    private final ModelPart cloth;

    private static final float[][] POSE_IDLE = {
            {0F, 0F, 0F},
            {5.5F, 0F, 0F},
            {0.1F, -1.3F, 0F},
            {-8.4F, 5.1F, 0F},
            {14.7F, 5.1F, 1.4F},
            {-7.6F, -3.8F, -1.4F},
            {0F, 0F, 0F},
            {0F, 0F, 0F},
            {2.8F, 1.3F, 13F},
            {-6.6F, 0F, 3.4F},
            {-7.9F, -5.5F, 2F},
            {1F, 1.3F, -13F},
            {-9.6F, 0F, -3.4F},
            {-3.5F, 11.6F, -2F},
            {-5.5F, 0F, 0F},
            {0F, 0F, 0F},
            {0F, 0F, 0F},
            {-5.5F, 0F, 0F},
            {0F, 0F, 0F},
            {0F, 0F, 0F},
            {-3.1F, 0F, -1.1F},
    };

    private static final String[] BONE_ORDER = {
            "root", "pelvis", "chest", "core", "head", "nose", "collar", "rod",
            "arm_l", "forearm_l", "fist_l", "arm_r", "forearm_r", "fist_r",
            "leg_l", "shin_l", "foot_l", "leg_r", "shin_r", "foot_r", "cloth"
    };

    private final ModelPart[] poseParts;
    private final float[][] basePosition;
    private final Map<String, Integer> boneIndex = new HashMap<>();

    /** 由 PuppetRenderer 每帧写入的攻击进度（0..1）。 */
    public float swingProgress;

    /** 由 PuppetRenderer 每帧写入的死亡进度（0..1）。 */
    public float deathProgress;

    public PuppetModel(ModelPart root) {
        this.root = root;
        this.pelvis = this.root.getChild("pelvis");
        this.chest = this.root.getChild("pelvis").getChild("chest");
        this.core = this.root.getChild("pelvis").getChild("chest").getChild("core");
        this.head = this.root.getChild("pelvis").getChild("chest").getChild("head");
        this.nose = this.root.getChild("pelvis").getChild("chest").getChild("head").getChild("nose");
        this.collar = this.root.getChild("pelvis").getChild("chest").getChild("collar");
        this.rod = this.root.getChild("pelvis").getChild("chest").getChild("rod");
        this.armL = this.root.getChild("pelvis").getChild("chest").getChild("arm_l");
        this.forearmL = this.root.getChild("pelvis").getChild("chest").getChild("arm_l").getChild("forearm_l");
        this.fistL = this.root.getChild("pelvis").getChild("chest").getChild("arm_l").getChild("forearm_l").getChild("fist_l");
        this.armR = this.root.getChild("pelvis").getChild("chest").getChild("arm_r");
        this.forearmR = this.root.getChild("pelvis").getChild("chest").getChild("arm_r").getChild("forearm_r");
        this.fistR = this.root.getChild("pelvis").getChild("chest").getChild("arm_r").getChild("forearm_r").getChild("fist_r");
        this.legL = this.root.getChild("pelvis").getChild("leg_l");
        this.shinL = this.root.getChild("pelvis").getChild("leg_l").getChild("shin_l");
        this.footL = this.root.getChild("pelvis").getChild("leg_l").getChild("shin_l").getChild("foot_l");
        this.legR = this.root.getChild("pelvis").getChild("leg_r");
        this.shinR = this.root.getChild("pelvis").getChild("leg_r").getChild("shin_r");
        this.footR = this.root.getChild("pelvis").getChild("leg_r").getChild("shin_r").getChild("foot_r");
        this.cloth = this.root.getChild("pelvis").getChild("cloth");

        this.poseParts = new ModelPart[] { this.root, this.pelvis, this.chest, this.core, this.head, this.nose, this.collar, this.rod, this.armL, this.forearmL, this.fistL, this.armR, this.forearmR, this.fistR, this.legL, this.shinL, this.footL, this.legR, this.shinR, this.footR, this.cloth };
        this.basePosition = new float[this.poseParts.length][3];
        for (int i = 0; i < this.poseParts.length; i++) {
            ModelPart part = this.poseParts[i];
            this.basePosition[i][0] = part.x;
            this.basePosition[i][1] = part.y;
            this.basePosition[i][2] = part.z;
            this.boneIndex.put(BONE_ORDER[i], i);
        }
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition pelvis = mesh.getRoot().addOrReplaceChild("pelvis",
                CubeListBuilder.create()
                .texOffs(0, 0)
                .addBox(-18F, -6F, -8F, 36F, 16F, 16F)
                .texOffs(104, 0)
                .addBox(-22F, -2F, -8F, 5F, 12F, 16F)
                .texOffs(104, 0)
                .addBox(17F, -2F, -8F, 5F, 12F, 16F)
                .texOffs(146, 0)
                .addBox(-19F, -2F, -9F, 5F, 6F, 18F)
                .texOffs(192, 0)
                .addBox(-2F, -2F, -13F, 4F, 6F, 6F)
                .texOffs(146, 0)
                .addBox(14F, -2F, -9F, 5F, 6F, 18F)
                .texOffs(146, 24)
                .addBox(-19F, -2F, 6F, 38F, 6F, 7F)
                .texOffs(236, 0)
                .addBox(-3F, -1F, -14F, 6F, 6F, 2F)
                .texOffs(104, 28)
                .addBox(-23F, 0F, -6F, 7F, 18F, 12F)
                .texOffs(104, 28)
                .addBox(16F, 0F, -6F, 7F, 18F, 12F),
                PartPose.offset(0F, -8F, 0F));
            PartDefinition chest = pelvis.addOrReplaceChild("chest",
                    CubeListBuilder.create()
                    .texOffs(142, 37)
                    .addBox(-24F, -26F, 12F, 48F, 26F, 6F)
                    .texOffs(0, 32)
                    .addBox(-24F, -26F, -6F, 13F, 26F, 19F)
                    .texOffs(0, 32)
                    .addBox(11F, -26F, -6F, 13F, 26F, 19F)
                    .texOffs(64, 69)
                    .addBox(-11F, -26F, -6F, 22F, 8F, 19F)
                    .texOffs(146, 69)
                    .addBox(-11F, -10F, -6F, 22F, 10F, 19F)
                    .texOffs(0, 77)
                    .addBox(-11F, -18F, 12F, 22F, 8F, 2F)
                    .texOffs(228, 69)
                    .addBox(-12F, -14F, -5F, 7F, 3F, 3F)
                    .texOffs(228, 75)
                    .addBox(-12F, -18F, -5F, 9F, 3F, 3F)
                    .texOffs(228, 69)
                    .addBox(5F, -14F, -5F, 7F, 3F, 3F)
                    .texOffs(228, 75)
                    .addBox(3F, -18F, -5F, 9F, 3F, 3F)
                    .texOffs(48, 77)
                    .addBox(-13F, -19F, -7F, 2F, 10F, 2F)
                    .texOffs(48, 77)
                    .addBox(11F, -19F, -7F, 2F, 10F, 2F)
                    .texOffs(0, 87)
                    .addBox(-11F, -19F, -7F, 22F, 2F, 2F)
                    .texOffs(0, 91)
                    .addBox(-11F, -11F, -7F, 22F, 2F, 2F)
                    .texOffs(0, 95)
                    .addBox(-36F, -30F, -1F, 14F, 12F, 14F)
                    .texOffs(0, 95)
                    .addBox(22F, -30F, -1F, 14F, 12F, 14F)
                    .texOffs(228, 81)
                    .addBox(-36F, -30F, -3F, 4F, 2F, 4F)
                    .texOffs(228, 81)
                    .addBox(32F, -30F, -3F, 4F, 2F, 4F)
                    .texOffs(244, 81)
                    .addBox(-34F, -25F, -2F, 4F, 3F, 1F)
                    .texOffs(244, 85)
                    .addBox(-34F, -25F, 13F, 4F, 3F, 1F)
                    .texOffs(244, 81)
                    .addBox(30F, -25F, -2F, 4F, 3F, 1F)
                    .texOffs(244, 85)
                    .addBox(30F, -25F, 13F, 4F, 3F, 1F)
                    .texOffs(56, 77)
                    .addBox(-24F, -26F, -6F, 2F, 2F, 2F)
                    .texOffs(56, 77)
                    .addBox(22F, -26F, -6F, 2F, 2F, 2F)
                    .texOffs(56, 96)
                    .addBox(-8F, -24F, 17F, 16F, 22F, 3F)
                    .texOffs(94, 96)
                    .addBox(-10F, -22F, 18F, 20F, 12F, 3F)
                    .texOffs(228, 87)
                    .addBox(-21F, -9F, -7F, 5F, 6F, 3F)
                    .texOffs(228, 96)
                    .addBox(5F, -11F, 18F, 7F, 7F, 3F)
                    .texOffs(140, 98)
                    .addBox(-2F, -23F, -7F, 4F, 2F, 2F)
                    .texOffs(152, 98)
                    .addBox(-2F, -5F, -7F, 4F, 2F, 2F)
                    .texOffs(164, 98)
                    .addBox(-24F, -2F, -7F, 13F, 2F, 2F)
                    .texOffs(164, 98)
                    .addBox(11F, -2F, -7F, 13F, 2F, 2F),
                    PartPose.offset(0F, -2F, -6F));
                PartDefinition core = chest.addOrReplaceChild("core",
                        CubeListBuilder.create()
                        .texOffs(140, 102)
                        .addBox(-7F, -3F, -6F, 14F, 6F, 8F)
                        .texOffs(194, 98)
                        .addBox(-3F, -1F, -7F, 6F, 3F, 1F),
                        PartPose.offset(0F, -14F, 6F));
                PartDefinition head = chest.addOrReplaceChild("head",
                        CubeListBuilder.create()
                        .texOffs(94, 116)
                        .addBox(-12F, -18F, -9F, 24F, 18F, 18F)
                        .texOffs(178, 116)
                        .addBox(-12F, -22F, -5F, 24F, 6F, 14F)
                        .texOffs(0, 121)
                        .addBox(-14F, -17F, -6F, 3F, 9F, 12F)
                        .texOffs(0, 121)
                        .addBox(11F, -17F, -6F, 3F, 9F, 12F)
                        .texOffs(30, 121)
                        .addBox(-12F, -13F, -11F, 24F, 3F, 3F)
                        .texOffs(30, 127)
                        .addBox(-13F, -8F, -9F, 2F, 6F, 6F)
                        .texOffs(30, 127)
                        .addBox(11F, -8F, -9F, 2F, 6F, 6F)
                        .texOffs(46, 127)
                        .addBox(-9F, -18F, 7F, 7F, 6F, 3F),
                        PartPose.offset(0F, -28F, 6F));
                    PartDefinition nose = head.addOrReplaceChild("nose",
                            CubeListBuilder.create()
                            .texOffs(66, 127)
                            .addBox(-3F, -1F, -2F, 6F, 5F, 5F)
                            .texOffs(46, 136)
                            .addBox(-2F, 1F, -3F, 4F, 3F, 2F),
                            PartPose.offset(0F, -10F, -11F));
                PartDefinition collar = chest.addOrReplaceChild("collar",
                        CubeListBuilder.create()
                        .texOffs(178, 136)
                        .addBox(-14F, -5F, -13F, 10F, 7F, 8F)
                        .texOffs(0, 142)
                        .addBox(-14F, -5F, 5F, 28F, 7F, 8F)
                        .texOffs(214, 136)
                        .addBox(-15F, -5F, -5F, 4F, 7F, 10F)
                        .texOffs(214, 136)
                        .addBox(11F, -5F, -5F, 4F, 7F, 10F)
                        .texOffs(72, 152)
                        .addBox(-14F, 0F, -14F, 28F, 2F, 2F)
                        .texOffs(178, 136)
                        .addBox(4F, -5F, -13F, 10F, 7F, 8F),
                        PartPose.offset(0F, -28F, 6F));
                PartDefinition rod = chest.addOrReplaceChild("rod",
                        CubeListBuilder.create()
                        .texOffs(178, 151)
                        .addBox(-5F, 0F, 1F, 10F, 6F, 4F)
                        .texOffs(242, 136)
                        .addBox(-2F, -14F, 2F, 4F, 16F, 2F)
                        .texOffs(72, 156)
                        .addBox(-20F, -16F, 2F, 40F, 4F, 2F)
                        .texOffs(206, 151)
                        .addBox(-22F, -17F, 2F, 2F, 6F, 2F)
                        .texOffs(206, 151)
                        .addBox(20F, -17F, 2F, 2F, 6F, 2F)
                        .texOffs(156, 152)
                        .addBox(-21F, -12F, 2F, 2F, 14F, 1F)
                        .texOffs(162, 152)
                        .addBox(19F, -16F, 2F, 2F, 14F, 1F)
                        .texOffs(168, 152)
                        .addBox(-1F, -18F, 4F, 2F, 14F, 1F)
                        .texOffs(214, 153)
                        .addBox(-4F, -6F, 5F, 8F, 4F, 3F)
                        .texOffs(236, 154)
                        .addBox(-7F, -8F, 6F, 3F, 8F, 1F),
                        PartPose.offset(0F, -24F, 18F));
                PartDefinition armL = chest.addOrReplaceChild("arm_l",
                        CubeListBuilder.create()
                        .texOffs(0, 157)
                        .addBox(-4F, -2F, -5F, 8F, 28F, 10F)
                        .texOffs(244, 154)
                        .addBox(-5F, 10F, -6F, 5F, 6F, 1F)
                        .texOffs(36, 157)
                        .addBox(-4F, 24F, 5F, 8F, 2F, 1F),
                        PartPose.offset(-28F, -26F, 6F));
                    PartDefinition forearmL = armL.addOrReplaceChild("forearm_l",
                            CubeListBuilder.create()
                            .texOffs(36, 160)
                            .addBox(-3F, -4F, -6F, 6F, 8F, 12F)
                            .texOffs(174, 161)
                            .addBox(-4F, -2F, -5F, 8F, 22F, 10F)
                            .texOffs(72, 162)
                            .addBox(-3F, 16F, -6F, 6F, 4F, 12F),
                            PartPose.offset(0F, 24F, 0F));
                        PartDefinition fistL = forearmL.addOrReplaceChild("fist_l",
                                CubeListBuilder.create()
                                .texOffs(108, 167)
                                .addBox(-8F, 0F, -7F, 12F, 16F, 14F),
                                PartPose.offset(0F, 16F, 0F));
                PartDefinition armR = chest.addOrReplaceChild("arm_r",
                        CubeListBuilder.create()
                        .texOffs(0, 157)
                        .addBox(-4F, -2F, -5F, 8F, 28F, 10F)
                        .texOffs(244, 154)
                        .addBox(0F, 10F, -6F, 5F, 6F, 1F)
                        .texOffs(36, 157)
                        .addBox(-4F, 24F, 5F, 8F, 2F, 1F),
                        PartPose.offset(28F, -26F, 6F));
                    PartDefinition forearmR = armR.addOrReplaceChild("forearm_r",
                            CubeListBuilder.create()
                            .texOffs(36, 160)
                            .addBox(-3F, -4F, -6F, 6F, 8F, 12F)
                            .texOffs(174, 161)
                            .addBox(-4F, -2F, -5F, 8F, 22F, 10F)
                            .texOffs(72, 162)
                            .addBox(-3F, 16F, -6F, 6F, 4F, 12F),
                            PartPose.offset(0F, 24F, 0F));
                        PartDefinition fistR = forearmR.addOrReplaceChild("fist_r",
                                CubeListBuilder.create()
                                .texOffs(108, 167)
                                .addBox(-4F, 0F, -7F, 12F, 16F, 14F),
                                PartPose.offset(0F, 16F, 0F));
            PartDefinition legL = pelvis.addOrReplaceChild("leg_l",
                    CubeListBuilder.create()
                    .texOffs(36, 180)
                    .addBox(-6F, -2F, -6F, 12F, 18F, 12F)
                    .texOffs(210, 160)
                    .addBox(-4F, 8F, -7F, 6F, 6F, 1F),
                    PartPose.offset(-8F, 0F, 0F));
                PartDefinition shinL = legL.addOrReplaceChild("shin_l",
                        CubeListBuilder.create()
                        .texOffs(210, 167)
                        .addBox(-5F, -1F, -7F, 10F, 3F, 13F)
                        .texOffs(210, 183)
                        .addBox(-5F, -2F, -6F, 10F, 12F, 12F),
                        PartPose.offset(0F, 14F, 0F));
                    PartDefinition footL = shinL.addOrReplaceChild("foot_l",
                            CubeListBuilder.create()
                            .texOffs(160, 193)
                            .addBox(-5F, -4F, -7F, 10F, 4F, 14F)
                            .texOffs(84, 197)
                            .addBox(-7F, -3F, -11F, 14F, 10F, 14F)
                            .texOffs(208, 207)
                            .addBox(-6F, 6F, -10F, 12F, 2F, 12F),
                            PartPose.offset(0F, 10F, 0F));
            PartDefinition legR = pelvis.addOrReplaceChild("leg_r",
                    CubeListBuilder.create()
                    .texOffs(36, 180)
                    .addBox(-6F, -2F, -6F, 12F, 18F, 12F)
                    .texOffs(210, 160)
                    .addBox(-2F, 8F, -7F, 6F, 6F, 1F),
                    PartPose.offset(8F, 0F, 0F));
                PartDefinition shinR = legR.addOrReplaceChild("shin_r",
                        CubeListBuilder.create()
                        .texOffs(210, 167)
                        .addBox(-5F, -1F, -7F, 10F, 3F, 13F)
                        .texOffs(210, 183)
                        .addBox(-5F, -2F, -6F, 10F, 12F, 12F),
                        PartPose.offset(0F, 14F, 0F));
                    PartDefinition footR = shinR.addOrReplaceChild("foot_r",
                            CubeListBuilder.create()
                            .texOffs(160, 193)
                            .addBox(-5F, -4F, -7F, 10F, 4F, 14F)
                            .texOffs(84, 197)
                            .addBox(-7F, -3F, -11F, 14F, 10F, 14F)
                            .texOffs(208, 207)
                            .addBox(-6F, 6F, -10F, 12F, 2F, 12F),
                            PartPose.offset(0F, 10F, 0F));
            PartDefinition cloth = pelvis.addOrReplaceChild("cloth",
                    CubeListBuilder.create()
                    .texOffs(0, 195)
                    .addBox(-18F, 0F, -13F, 4F, 12F, 4F)
                    .texOffs(16, 195)
                    .addBox(-2F, 0F, -13F, 4F, 12F, 4F)
                    .texOffs(0, 195)
                    .addBox(14F, 0F, -13F, 4F, 12F, 4F)
                    .texOffs(140, 197)
                    .addBox(-18F, 11F, -13F, 4F, 9F, 2F)
                    .texOffs(140, 208)
                    .addBox(-2F, 11F, -13F, 4F, 9F, 2F)
                    .texOffs(140, 197)
                    .addBox(14F, 11F, -13F, 4F, 9F, 2F)
                    .texOffs(0, 211)
                    .addBox(-14F, 0F, 10F, 28F, 14F, 3F)
                    .texOffs(62, 210)
                    .addBox(2F, 13F, 10F, 7F, 7F, 3F),
                    PartPose.offset(0F, 0F, 0F));

        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(UndeadPuppet entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        resetPose();

        // 死亡优先：直接播放作者 death，并停在最后一帧；渲染器已关闭原版侧倒。
        if (this.deathProgress > 0.0F) {
            Clip death = CLIPS.get("death");
            applyClip(death, this.deathProgress * death.length, 1.0F);
            return;
        }

        float move = Mth.clamp(limbSwingAmount, 0.0F, 1.0F);
        float ageSeconds = ageInTicks / 20.0F;

        Clip idle = CLIPS.get("idle");
        applyClip(idle, ageSeconds, 1.0F);

        // limbSwing 是距离累计相位；换算成走路循环时间，移动越快播得越快，静止时权重为 0。
        Clip walk = CLIPS.get("walk");
        if (walk != null && move > 0.001F) {
            float cycles = limbSwing * 0.6662F / Mth.TWO_PI;
            applyClip(walk, cycles * walk.length, move);
        }

        // 攻击由 getAttackAnim(partialTick) 驱动；实体挥拳时长已拉到 28tick=1.4s。
        float swing = Mth.clamp(this.swingProgress, 0.0F, 1.0F);
        if (swing > 0.0F) {
            Clip attack = CLIPS.get("attack");
            if (attack != null) {
                float attackWeight = Mth.clamp(swing * 8.0F, 0.0F, 1.0F);
                applyClip(attack, swing * attack.length, attackWeight);
            }
        }

        // 头部视线只做小范围叠加，作者动画里的头部姿态仍然是主体。
        this.head.yRot += netHeadYaw * DEG * 0.25F;
        this.head.xRot += headPitch * DEG * 0.18F;
    }

    private void resetPose() {
        for (int i = 0; i < this.poseParts.length; i++) {
            ModelPart part = this.poseParts[i];
            part.xRot = 0.0F;
            part.yRot = 0.0F;
            part.zRot = 0.0F;
            part.x = this.basePosition[i][0];
            part.y = this.basePosition[i][1];
            part.z = this.basePosition[i][2];
        }
    }

    private void applyClip(Clip clip, float time, float weight) {
        if (clip == null || weight <= 0.0F) {
            return;
        }
        for (Map.Entry<String, Channel> entry : clip.bones.entrySet()) {
            Integer index = this.boneIndex.get(entry.getKey());
            if (index == null) {
                continue;
            }
            ModelPart part = this.poseParts[index];
            Channel channel = entry.getValue();

            float[] rotation = sample(channel.rotation, time, clip.loop, clip.length);
            if (rotation != null) {
                float x = rotation[0] * DEG;
                float y = rotation[1] * DEG;
                float z = rotation[2] * DEG;
                if (weight >= 1.0F) {
                    part.xRot = x;
                    part.yRot = y;
                    part.zRot = z;
                } else {
                    part.xRot = Mth.lerp(weight, part.xRot, x);
                    part.yRot = Mth.lerp(weight, part.yRot, y);
                    part.zRot = Mth.lerp(weight, part.zRot, z);
                }
            }

            float[] position = sample(channel.position, time, clip.loop, clip.length);
            if (position != null) {
                // Bedrock 的 y 向上，Java ModelPart 的 y 向下；x/z 与基础偏移保持一致。
                float x = this.basePosition[index][0] + position[0];
                float y = this.basePosition[index][1] - position[1];
                float z = this.basePosition[index][2] + position[2];
                if (weight >= 1.0F) {
                    part.setPos(x, y, z);
                } else {
                    part.x = Mth.lerp(weight, part.x, x);
                    part.y = Mth.lerp(weight, part.y, y);
                    part.z = Mth.lerp(weight, part.z, z);
                }
            }
        }
    }

    private static float[] sample(List<KeyFrame> keys, float time, boolean loop, float length) {
        if (keys.isEmpty()) {
            return null;
        }
        if (loop && length > 0.0F) {
            time %= length;
        }
        if (time <= keys.get(0).time) {
            return keys.get(0).value;
        }
        KeyFrame last = keys.get(keys.size() - 1);
        if (time >= last.time) {
            return last.value;
        }
        for (int i = 0; i < keys.size() - 1; i++) {
            KeyFrame a = keys.get(i);
            KeyFrame b = keys.get(i + 1);
            if (time >= a.time && time <= b.time) {
                float span = b.time - a.time;
                float t = span <= 0.0F ? 0.0F : (time - a.time) / span;
                return new float[] {
                        a.value[0] + (b.value[0] - a.value[0]) * t,
                        a.value[1] + (b.value[1] - a.value[1]) * t,
                        a.value[2] + (b.value[2] - a.value[2]) * t
                };
            }
        }
        return last.value;
    }

    private static Map<String, Clip> loadClips() {
        Map<String, Clip> result = new HashMap<>();
        try (InputStream input = PuppetModel.class.getResourceAsStream(ANIMATION_RESOURCE)) {
            if (input == null) {
                throw new IllegalStateException("缺少傀儡动画资源: " + ANIMATION_RESOURCE);
            }
            JsonObject root = JsonParser.parseReader(
                    new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject animations = root.getAsJsonObject("animations");
            for (Map.Entry<String, JsonElement> entry : animations.entrySet()) {
                JsonObject object = entry.getValue().getAsJsonObject();
                Clip clip = new Clip();
                clip.length = object.has("animation_length")
                        ? object.get("animation_length").getAsFloat() : 0.0F;
                JsonElement loop = object.get("loop");
                clip.loop = loop != null && loop.isJsonPrimitive() && loop.getAsBoolean();

                JsonObject bones = object.getAsJsonObject("bones");
                for (Map.Entry<String, JsonElement> boneEntry : bones.entrySet()) {
                    JsonObject bone = boneEntry.getValue().getAsJsonObject();
                    Channel channel = new Channel();
                    readKeyFrames(bone, "rotation", channel.rotation);
                    readKeyFrames(bone, "position", channel.position);
                    clip.bones.put(boneEntry.getKey(), channel);
                }
                result.put(entry.getKey(), clip);
            }
        } catch (Exception exception) {
            throw new ExceptionInInitializerError(exception);
        }
        return result;
    }

    private static void readKeyFrames(JsonObject bone, String key, List<KeyFrame> output) {
        if (!bone.has(key)) {
            return;
        }
        JsonObject frames = bone.getAsJsonObject(key);
        for (Map.Entry<String, JsonElement> entry : frames.entrySet()) {
            JsonArray array = entry.getValue().getAsJsonArray();
            float[] value = new float[3];
            for (int i = 0; i < Math.min(3, array.size()); i++) {
                value[i] = array.get(i).getAsFloat();
            }
            output.add(new KeyFrame(Float.parseFloat(entry.getKey()), value));
        }
        output.sort((a, b) -> Float.compare(a.time, b.time));
    }
}
