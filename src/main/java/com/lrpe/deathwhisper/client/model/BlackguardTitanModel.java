package com.lrpe.deathwhisper.client.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.lrpe.deathwhisper.undead.BlackguardTitan;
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
 * 黑铠殓骸（skeleton）模型：由桌面 `亡语/skeleton` 的 Bedrock geo 转换
 * （23 骨 / 256x256 / 178 箱体）。
 *
 * <p>带完整腿骨的重甲骷髅：静止播 idle，移动按 limbSwing 相位混入 walk，
 * 近战挥击时由渲染器写入的 swingProgress 0..1 驱动一次性 attack。
 * 动画运行时从 `/assets/deathwhisper/animations/blackguard_titan.animation.json` 采样。
 */
public class BlackguardTitanModel extends HierarchicalModel<BlackguardTitan> {

    private static final float DEG = Mth.DEG_TO_RAD;
    private static final float TWO_PI = (float) (Math.PI * 2.0);
    private static final String ANIMATION_RESOURCE =
            "/assets/deathwhisper/animations/blackguard_titan.animation.json";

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
    private final ModelPart lumbar;
    private final ModelPart thoracic;
    private final ModelPart chest;
    private final ModelPart cage;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart arm_l;
    private final ModelPart fore_l;
    private final ModelPart hand_l;
    private final ModelPart arm_r;
    private final ModelPart fore_r;
    private final ModelPart hand_r;
    private final ModelPart leg_l;
    private final ModelPart shin_l;
    private final ModelPart foot_l;
    private final ModelPart toe_l;
    private final ModelPart leg_r;
    private final ModelPart shin_r;
    private final ModelPart foot_r;
    private final ModelPart toe_r;

    private static final String[] BONE_ORDER = {"root", "pelvis", "lumbar", "thoracic", "chest", "cage", "neck", "head", "jaw", "arm_l", "fore_l", "hand_l", "arm_r", "fore_r", "hand_r", "leg_l", "shin_l", "foot_l", "toe_l", "leg_r", "shin_r", "foot_r", "toe_r"};

    private final ModelPart[] poseParts;
    private final float[][] basePosition;
    private final Map<String, Integer> boneIndex = new HashMap<>();

    /** 渲染器每帧写入的插值挥击进度 0..1（{@code entity.getAttackAnim(partialTick)}）。 */
    public float swingProgress;

    public BlackguardTitanModel(ModelPart root) {
        this.root = root;
        this.pelvis = this.root.getChild("pelvis");
        this.lumbar = pelvis.getChild("lumbar");
        this.thoracic = lumbar.getChild("thoracic");
        this.chest = thoracic.getChild("chest");
        this.cage = chest.getChild("cage");
        this.neck = chest.getChild("neck");
        this.head = neck.getChild("head");
        this.jaw = head.getChild("jaw");
        this.arm_l = chest.getChild("arm_l");
        this.fore_l = arm_l.getChild("fore_l");
        this.hand_l = fore_l.getChild("hand_l");
        this.arm_r = chest.getChild("arm_r");
        this.fore_r = arm_r.getChild("fore_r");
        this.hand_r = fore_r.getChild("hand_r");
        this.leg_l = pelvis.getChild("leg_l");
        this.shin_l = leg_l.getChild("shin_l");
        this.foot_l = shin_l.getChild("foot_l");
        this.toe_l = foot_l.getChild("toe_l");
        this.leg_r = pelvis.getChild("leg_r");
        this.shin_r = leg_r.getChild("shin_r");
        this.foot_r = shin_r.getChild("foot_r");
        this.toe_r = foot_r.getChild("toe_r");

        this.poseParts = new ModelPart[] {this.root, this.pelvis, this.lumbar, this.thoracic, this.chest, this.cage, this.neck, this.head, this.jaw, this.arm_l, this.fore_l, this.hand_l, this.arm_r, this.fore_r, this.hand_r, this.leg_l, this.shin_l, this.foot_l, this.toe_l, this.leg_r, this.shin_r, this.foot_r, this.toe_r};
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
                        .addBox(-7F, -2F, -3F, 14F, 7F, 7F)
                        .texOffs(42, 0)
                        .addBox(-12F, -7F, -2F, 5F, 8F, 5F)
                        .texOffs(42, 0)
                        .addBox(7F, -7F, -2F, 5F, 8F, 5F)
                        .texOffs(62, 0)
                        .addBox(-3F, 2F, 1F, 6F, 5F, 3F)
                        .texOffs(80, 0)
                        .addBox(-4F, 1F, -5F, 8F, 4F, 3F)
                        .texOffs(110, 0)
                        .addBox(-3F, -6F, -1F, 6F, 4F, 3F)
                        .texOffs(128, 0)
                        .addBox(-1F, -8F, 2F, 2F, 7F, 3F)
                        .texOffs(138, 0)
                        .addBox(-6F, 0F, -4F, 12F, 4F, 8F)
                        .texOffs(178, 0)
                        .addBox(-6F, -1F, -4F, 12F, 1F, 8F)
                        .texOffs(218, 0)
                        .addBox(-2F, 0F, -5F, 4F, 3F, 1F)
                        .texOffs(228, 0)
                        .addBox(-3F, 4F, -5F, 6F, 6F, 1F)
                        .texOffs(242, 0)
                        .addBox(-3F, 10F, -5F, 6F, 1F, 1F)
                        .texOffs(242, 2)
                        .addBox(-7F, 4F, -6F, 4F, 6F, 2F)
                        .texOffs(80, 7)
                        .addBox(-7F, 10F, -6F, 4F, 1F, 2F)
                        .texOffs(242, 2)
                        .addBox(3F, 4F, -6F, 4F, 6F, 2F)
                        .texOffs(80, 7)
                        .addBox(3F, 10F, -6F, 4F, 1F, 2F),
                PartPose.offset(0F, -3F, 6F));
        PartDefinition pelvis_r0 = pelvis.addOrReplaceChild("pelvis_r0",
                CubeListBuilder.create()
                        .texOffs(102, 0)
                        .addBox(-1F, -3F, -1F, 2F, 5F, 2F),
                PartPose.offsetAndRotation(-6F, 2F, -2F, 0F, 0.7854F, 0F));
        PartDefinition pelvis_r1 = pelvis.addOrReplaceChild("pelvis_r1",
                CubeListBuilder.create()
                        .texOffs(102, 0)
                        .addBox(-1F, -3F, -1F, 2F, 5F, 2F),
                PartPose.offsetAndRotation(6F, 2F, -2F, 0F, -0.7854F, 0F));
        PartDefinition lumbar = pelvis.addOrReplaceChild("lumbar",
                CubeListBuilder.create()
                        .texOffs(92, 7)
                        .addBox(-3F, -4F, -2F, 6F, 4F, 4F)
                        .texOffs(92, 7)
                        .addBox(-3F, -8F, -3F, 6F, 4F, 4F)
                        .texOffs(218, 4)
                        .addBox(-1F, -8F, 2F, 2F, 8F, 2F),
                PartPose.offset(0F, -6F, 0F));
        PartDefinition thoracic = lumbar.addOrReplaceChild("thoracic",
                CubeListBuilder.create()
                        .texOffs(92, 7)
                        .addBox(-3F, -4F, -4F, 6F, 4F, 4F)
                        .texOffs(92, 7)
                        .addBox(-3F, -8F, -5F, 6F, 4F, 4F)
                        .texOffs(112, 7)
                        .addBox(-1F, -9F, -1F, 2F, 9F, 3F)
                        .texOffs(178, 9)
                        .addBox(-2F, -8F, 2F, 4F, 5F, 7F),
                PartPose.offset(0F, -6F, 0F));
        PartDefinition chest = thoracic.addOrReplaceChild("chest",
                CubeListBuilder.create()
                        .texOffs(92, 7)
                        .addBox(-3F, -4F, -6F, 6F, 4F, 4F)
                        .texOffs(62, 10)
                        .addBox(-13F, -3F, -1F, 9F, 6F, 3F)
                        .texOffs(62, 10)
                        .addBox(4F, -3F, -1F, 9F, 6F, 3F)
                        .texOffs(226, 10)
                        .addBox(-12F, -2F, -7F, 10F, 2F, 2F)
                        .texOffs(226, 10)
                        .addBox(2F, -2F, -7F, 10F, 2F, 2F)
                        .texOffs(200, 9)
                        .addBox(-14F, -2F, -5F, 3F, 2F, 3F)
                        .texOffs(200, 9)
                        .addBox(11F, -2F, -5F, 3F, 2F, 3F)
                        .texOffs(122, 10)
                        .addBox(-15F, -3F, -5F, 4F, 4F, 4F)
                        .texOffs(122, 10)
                        .addBox(11F, -3F, -5F, 4F, 4F, 4F)
                        .texOffs(138, 12)
                        .addBox(-17F, -8F, -6F, 7F, 6F, 6F)
                        .texOffs(0, 14)
                        .addBox(-17F, -9F, -6F, 7F, 1F, 6F)
                        .texOffs(26, 14)
                        .addBox(-17F, -2F, -5F, 6F, 5F, 5F)
                        .texOffs(138, 12)
                        .addBox(10F, -8F, -6F, 7F, 6F, 6F)
                        .texOffs(0, 14)
                        .addBox(10F, -9F, -6F, 7F, 1F, 6F)
                        .texOffs(26, 14)
                        .addBox(11F, -2F, -5F, 6F, 5F, 5F)
                        .texOffs(200, 14)
                        .addBox(-6F, 10F, -4F, 12F, 3F, 2F)
                        .texOffs(48, 19)
                        .addBox(-7F, 6F, -6F, 14F, 4F, 2F)
                        .texOffs(80, 19)
                        .addBox(-8F, 2F, -8F, 16F, 4F, 2F)
                        .texOffs(200, 19)
                        .addBox(-8F, -4F, -10F, 16F, 6F, 2F)
                        .texOffs(164, 21)
                        .addBox(-8F, -5F, -10F, 16F, 1F, 2F)
                        .texOffs(236, 14)
                        .addBox(-8F, -2F, 2F, 5F, 10F, 2F)
                        .texOffs(236, 14)
                        .addBox(3F, -2F, 2F, 5F, 10F, 2F),
                PartPose.offset(0F, -9F, 0F));
        PartDefinition chest_r0 = chest.addOrReplaceChild("chest_r0",
                CubeListBuilder.create()
                        .texOffs(164, 12)
                        .addBox(-1F, -1F, -1F, 2F, 2F, 2F),
                PartPose.offsetAndRotation(-16F, 2F, -5F, 0F, 0.7854F, 0F));
        PartDefinition chest_r1 = chest.addOrReplaceChild("chest_r1",
                CubeListBuilder.create()
                        .texOffs(164, 12)
                        .addBox(-1F, -1F, -1F, 2F, 2F, 2F),
                PartPose.offsetAndRotation(16F, 2F, -5F, 0F, -0.7854F, 0F));
        PartDefinition cage = chest.addOrReplaceChild("cage",
                CubeListBuilder.create()
                        .texOffs(122, 18)
                        .addBox(-2F, -4F, -9F, 4F, 9F, 3F)
                        .texOffs(0, 21)
                        .addBox(-11F, 11F, 1F, 8F, 2F, 2F)
                        .texOffs(20, 24)
                        .addBox(-13F, 11F, -2F, 3F, 2F, 5F)
                        .texOffs(136, 24)
                        .addBox(-10F, 11F, -3F, 5F, 2F, 2F)
                        .texOffs(0, 21)
                        .addBox(3F, 11F, 1F, 8F, 2F, 2F)
                        .texOffs(20, 24)
                        .addBox(10F, 11F, -2F, 3F, 2F, 5F)
                        .texOffs(136, 24)
                        .addBox(5F, 11F, -3F, 5F, 2F, 2F)
                        .texOffs(0, 21)
                        .addBox(-11F, 9F, 0F, 8F, 2F, 2F)
                        .texOffs(20, 24)
                        .addBox(-13F, 9F, -3F, 3F, 2F, 5F)
                        .texOffs(136, 24)
                        .addBox(-10F, 9F, -4F, 5F, 2F, 2F)
                        .texOffs(150, 24)
                        .addBox(3F, 9F, 0F, 8F, 2F, 2F)
                        .texOffs(170, 24)
                        .addBox(10F, 9F, -3F, 3F, 2F, 5F)
                        .texOffs(186, 24)
                        .addBox(5F, 9F, -4F, 5F, 2F, 2F)
                        .texOffs(0, 21)
                        .addBox(-11F, 7F, -1F, 8F, 2F, 2F)
                        .texOffs(20, 24)
                        .addBox(-13F, 7F, -4F, 3F, 2F, 5F)
                        .texOffs(136, 24)
                        .addBox(-10F, 7F, -5F, 5F, 2F, 2F)
                        .texOffs(0, 25)
                        .addBox(3F, 7F, -1F, 8F, 2F, 2F)
                        .texOffs(36, 25)
                        .addBox(10F, 7F, -4F, 3F, 2F, 5F)
                        .texOffs(52, 25)
                        .addBox(5F, 7F, -5F, 5F, 2F, 2F)
                        .texOffs(0, 21)
                        .addBox(-11F, 5F, -2F, 8F, 2F, 2F)
                        .texOffs(20, 24)
                        .addBox(-13F, 5F, -5F, 3F, 2F, 5F)
                        .texOffs(136, 24)
                        .addBox(-10F, 5F, -6F, 5F, 2F, 2F)
                        .texOffs(66, 25)
                        .addBox(3F, 5F, -2F, 8F, 2F, 2F)
                        .texOffs(86, 25)
                        .addBox(10F, 5F, -5F, 3F, 2F, 5F)
                        .texOffs(102, 25)
                        .addBox(5F, 5F, -6F, 5F, 2F, 2F)
                        .texOffs(0, 21)
                        .addBox(-11F, 3F, -3F, 8F, 2F, 2F)
                        .texOffs(20, 24)
                        .addBox(-12F, 3F, -6F, 3F, 2F, 5F)
                        .texOffs(236, 26)
                        .addBox(-9F, 3F, -7F, 7F, 2F, 2F)
                        .texOffs(200, 27)
                        .addBox(3F, 3F, -3F, 8F, 2F, 2F)
                        .texOffs(220, 27)
                        .addBox(9F, 3F, -6F, 3F, 2F, 5F)
                        .texOffs(236, 26)
                        .addBox(2F, 3F, -7F, 7F, 2F, 2F)
                        .texOffs(0, 21)
                        .addBox(-11F, 1F, -4F, 8F, 2F, 2F)
                        .texOffs(20, 24)
                        .addBox(-12F, 1F, -7F, 3F, 2F, 5F)
                        .texOffs(236, 26)
                        .addBox(-9F, 1F, -8F, 7F, 2F, 2F)
                        .texOffs(136, 28)
                        .addBox(3F, 1F, -4F, 8F, 2F, 2F)
                        .texOffs(0, 29)
                        .addBox(9F, 1F, -7F, 3F, 2F, 5F)
                        .texOffs(52, 29)
                        .addBox(2F, 1F, -8F, 7F, 2F, 2F)
                        .texOffs(0, 21)
                        .addBox(-11F, -1F, -5F, 8F, 2F, 2F)
                        .texOffs(20, 24)
                        .addBox(-12F, -1F, -8F, 3F, 2F, 5F)
                        .texOffs(236, 26)
                        .addBox(-9F, -1F, -9F, 7F, 2F, 2F)
                        .texOffs(102, 29)
                        .addBox(3F, -1F, -5F, 8F, 2F, 2F)
                        .texOffs(70, 29)
                        .addBox(9F, -1F, -8F, 3F, 2F, 5F)
                        .texOffs(236, 30)
                        .addBox(2F, -1F, -9F, 7F, 2F, 2F),
                PartPose.offset(0F, 0F, 0F));
        PartDefinition neck = chest.addOrReplaceChild("neck",
                CubeListBuilder.create()
                        .texOffs(16, 31)
                        .addBox(-3F, -4F, -3F, 6F, 6F, 4F)
                        .texOffs(156, 28)
                        .addBox(-2F, -3F, -5F, 4F, 3F, 2F)
                        .texOffs(168, 31)
                        .addBox(-4F, -2F, -5F, 8F, 3F, 2F)
                        .texOffs(188, 31)
                        .addBox(-4F, -3F, -5F, 8F, 1F, 2F)
                        .texOffs(122, 32)
                        .addBox(-4F, -3F, 1F, 8F, 4F, 2F),
                PartPose.offset(0F, -4F, 0F));
        PartDefinition head = neck.addOrReplaceChild("head",
                CubeListBuilder.create()
                        .texOffs(188, 34)
                        .addBox(-7F, -12F, -6F, 14F, 12F, 8F)
                        .texOffs(36, 33)
                        .addBox(-5F, -8F, 2F, 10F, 6F, 3F)
                        .texOffs(86, 33)
                        .addBox(-7F, -7F, -8F, 14F, 2F, 2F)
                        .texOffs(142, 32)
                        .addBox(-7F, -2F, -8F, 2F, 3F, 2F)
                        .texOffs(142, 32)
                        .addBox(5F, -2F, -8F, 2F, 3F, 2F)
                        .texOffs(150, 33)
                        .addBox(-10F, -12F, -3F, 4F, 5F, 4F)
                        .texOffs(150, 33)
                        .addBox(6F, -12F, -3F, 4F, 5F, 4F)
                        .texOffs(232, 34)
                        .addBox(-13F, -16F, -2F, 3F, 7F, 3F)
                        .texOffs(232, 34)
                        .addBox(10F, -16F, -2F, 3F, 7F, 3F)
                        .texOffs(62, 33)
                        .addBox(-7F, -5F, -8F, 2F, 4F, 2F)
                        .texOffs(62, 33)
                        .addBox(5F, -5F, -8F, 2F, 4F, 2F)
                        .texOffs(244, 34)
                        .addBox(-5F, -2F, -8F, 4F, 1F, 2F)
                        .texOffs(244, 34)
                        .addBox(1F, -2F, -8F, 4F, 1F, 2F)
                        .texOffs(0, 36)
                        .addBox(-1F, -7F, -9F, 2F, 6F, 3F)
                        .texOffs(70, 36)
                        .addBox(-3F, -2F, -9F, 2F, 3F, 3F)
                        .texOffs(70, 36)
                        .addBox(1F, -2F, -9F, 2F, 3F, 3F)
                        .texOffs(166, 36)
                        .addBox(-5F, -1F, -7F, 10F, 5F, 1F)
                        .texOffs(80, 37)
                        .addBox(-7F, -1F, -8F, 2F, 3F, 2F)
                        .texOffs(80, 37)
                        .addBox(-3F, -1F, -8F, 2F, 3F, 2F)
                        .texOffs(80, 37)
                        .addBox(1F, -1F, -8F, 2F, 3F, 2F)
                        .texOffs(80, 37)
                        .addBox(5F, -1F, -8F, 2F, 3F, 2F)
                        .texOffs(88, 38)
                        .addBox(-8F, -15F, -8F, 16F, 8F, 13F)
                        .texOffs(10, 42)
                        .addBox(-8F, -7F, -8F, 16F, 1F, 13F)
                        .texOffs(146, 42)
                        .addBox(-6F, -8F, -10F, 12F, 2F, 2F)
                        .texOffs(244, 37)
                        .addBox(-1F, -6F, -10F, 2F, 4F, 1F)
                        .texOffs(68, 42)
                        .addBox(-2F, -11F, -9F, 4F, 3F, 1F)
                        .texOffs(78, 42)
                        .addBox(-8F, -6F, -7F, 1F, 6F, 3F)
                        .texOffs(78, 42)
                        .addBox(7F, -6F, -7F, 1F, 6F, 3F),
                PartPose.offset(0F, -4F, 0F));
        PartDefinition jaw = head.addOrReplaceChild("jaw",
                CubeListBuilder.create()
                        .texOffs(232, 44)
                        .addBox(-4F, 4F, -2F, 8F, 3F, 3F)
                        .texOffs(174, 42)
                        .addBox(-2F, 4F, -3F, 4F, 3F, 1F)
                        .texOffs(0, 45)
                        .addBox(-6F, -2F, 0F, 2F, 6F, 2F)
                        .texOffs(0, 45)
                        .addBox(4F, -2F, 0F, 2F, 6F, 2F)
                        .texOffs(68, 46)
                        .addBox(-5F, 2F, -2F, 2F, 2F, 2F)
                        .texOffs(68, 46)
                        .addBox(-1F, 2F, -2F, 2F, 2F, 2F)
                        .texOffs(68, 46)
                        .addBox(3F, 2F, -2F, 2F, 2F, 2F),
                PartPose.offset(0F, 0F, -6F));
        PartDefinition arm_l = chest.addOrReplaceChild("arm_l",
                CubeListBuilder.create()
                        .texOffs(146, 46)
                        .addBox(-2F, 0F, -2F, 3F, 13F, 3F)
                        .texOffs(158, 46)
                        .addBox(-2F, 10F, 1F, 2F, 3F, 2F),
                PartPose.offset(-13F, -3F, -2F));
        PartDefinition arm_l_r0 = arm_l.addOrReplaceChild("arm_l_r0",
                CubeListBuilder.create()
                        .texOffs(166, 46)
                        .addBox(-1F, -1F, -1F, 2F, 2F, 2F),
                PartPose.offsetAndRotation(-1F, 12F, -3F, 0.7854F, 0F, 0F));
        PartDefinition fore_l = arm_l.addOrReplaceChild("fore_l",
                CubeListBuilder.create()
                        .texOffs(166, 50)
                        .addBox(-3F, 0F, -2F, 4F, 10F, 4F)
                        .texOffs(68, 50)
                        .addBox(-1F, 1F, 2F, 2F, 8F, 2F)
                        .texOffs(232, 50)
                        .addBox(-4F, 2F, -3F, 4F, 6F, 7F)
                        .texOffs(182, 54)
                        .addBox(-4F, 1F, -3F, 4F, 1F, 7F),
                PartPose.offset(0F, 13F, 0F));
        PartDefinition hand_l = fore_l.addOrReplaceChild("hand_l",
                CubeListBuilder.create()
                        .texOffs(204, 54)
                        .addBox(-3F, 0F, -2F, 4F, 6F, 4F)
                        .texOffs(0, 56)
                        .addBox(-4F, 6F, -3F, 8F, 8F, 7F),
                PartPose.offset(0F, 10F, 0F));
        PartDefinition arm_r = chest.addOrReplaceChild("arm_r",
                CubeListBuilder.create()
                        .texOffs(146, 46)
                        .addBox(-1F, 0F, -2F, 3F, 13F, 3F)
                        .texOffs(158, 46)
                        .addBox(0F, 10F, 1F, 2F, 3F, 2F),
                PartPose.offset(13F, -3F, -2F));
        PartDefinition arm_r_r0 = arm_r.addOrReplaceChild("arm_r_r0",
                CubeListBuilder.create()
                        .texOffs(166, 46)
                        .addBox(-1F, -1F, -1F, 2F, 2F, 2F),
                PartPose.offsetAndRotation(1F, 12F, -3F, 0.7854F, 0F, 0F));
        PartDefinition fore_r = arm_r.addOrReplaceChild("fore_r",
                CubeListBuilder.create()
                        .texOffs(166, 50)
                        .addBox(-1F, 0F, -2F, 4F, 10F, 4F)
                        .texOffs(68, 50)
                        .addBox(-1F, 1F, 2F, 2F, 8F, 2F)
                        .texOffs(232, 50)
                        .addBox(0F, 2F, -3F, 4F, 6F, 7F)
                        .texOffs(182, 54)
                        .addBox(0F, 1F, -3F, 4F, 1F, 7F),
                PartPose.offset(0F, 13F, 0F));
        PartDefinition hand_r = fore_r.addOrReplaceChild("hand_r",
                CubeListBuilder.create()
                        .texOffs(204, 54)
                        .addBox(-1F, 0F, -2F, 4F, 6F, 4F)
                        .texOffs(0, 56)
                        .addBox(-4F, 6F, -3F, 8F, 8F, 7F),
                PartPose.offset(0F, 10F, 0F));
        PartDefinition leg_l = pelvis.addOrReplaceChild("leg_l",
                CubeListBuilder.create()
                        .texOffs(30, 56)
                        .addBox(-3F, 0F, -2F, 4F, 12F, 5F)
                        .texOffs(76, 51)
                        .addBox(-5F, 0F, -1F, 2F, 4F, 3F)
                        .texOffs(220, 54)
                        .addBox(-2F, 10F, -5F, 3F, 4F, 3F)
                        .texOffs(48, 56)
                        .addBox(-5F, 0F, -2F, 3F, 6F, 5F),
                PartPose.offset(-7F, 0F, 0F));
        PartDefinition shin_l = leg_l.addOrReplaceChild("shin_l",
                CubeListBuilder.create()
                        .texOffs(76, 59)
                        .addBox(-3F, 0F, -2F, 3F, 11F, 4F)
                        .texOffs(158, 51)
                        .addBox(0F, 1F, 0F, 1F, 9F, 2F)
                        .texOffs(90, 59)
                        .addBox(-3F, 2F, -4F, 4F, 7F, 6F)
                        .texOffs(110, 59)
                        .addBox(-3F, 1F, -4F, 4F, 1F, 6F),
                PartPose.offset(0F, 12F, 0F));
        PartDefinition foot_l = shin_l.addOrReplaceChild("foot_l",
                CubeListBuilder.create()
                        .texOffs(130, 59)
                        .addBox(-2F, -1F, 1F, 3F, 3F, 3F)
                        .texOffs(220, 63)
                        .addBox(-4F, 1F, -8F, 9F, 4F, 9F),
                PartPose.offset(0F, 10F, 1F));
        PartDefinition toe_l = foot_l.addOrReplaceChild("toe_l",
                CubeListBuilder.create()
                        .texOffs(64, 60)
                        .addBox(3F, -1F, -3F, 2F, 3F, 3F)
                        .texOffs(64, 60)
                        .addBox(1F, -1F, -3F, 2F, 3F, 3F)
                        .texOffs(64, 60)
                        .addBox(-1F, -1F, -3F, 2F, 3F, 3F)
                        .texOffs(64, 60)
                        .addBox(-3F, -1F, -3F, 2F, 3F, 3F),
                PartPose.offset(0F, 3F, -8F));
        PartDefinition leg_r = pelvis.addOrReplaceChild("leg_r",
                CubeListBuilder.create()
                        .texOffs(30, 56)
                        .addBox(-1F, 0F, -2F, 4F, 12F, 5F)
                        .texOffs(76, 51)
                        .addBox(3F, 0F, -1F, 2F, 4F, 3F)
                        .texOffs(220, 54)
                        .addBox(-1F, 10F, -5F, 3F, 4F, 3F)
                        .texOffs(48, 56)
                        .addBox(2F, 0F, -2F, 3F, 6F, 5F),
                PartPose.offset(7F, 0F, 0F));
        PartDefinition shin_r = leg_r.addOrReplaceChild("shin_r",
                CubeListBuilder.create()
                        .texOffs(76, 59)
                        .addBox(0F, 0F, -2F, 3F, 11F, 4F)
                        .texOffs(158, 51)
                        .addBox(-1F, 1F, 0F, 1F, 9F, 2F)
                        .texOffs(90, 59)
                        .addBox(-1F, 2F, -4F, 4F, 7F, 6F)
                        .texOffs(110, 59)
                        .addBox(-1F, 1F, -4F, 4F, 1F, 6F),
                PartPose.offset(0F, 12F, 0F));
        PartDefinition foot_r = shin_r.addOrReplaceChild("foot_r",
                CubeListBuilder.create()
                        .texOffs(130, 59)
                        .addBox(-1F, -1F, 1F, 3F, 3F, 3F)
                        .texOffs(220, 63)
                        .addBox(-5F, 1F, -8F, 9F, 4F, 9F),
                PartPose.offset(0F, 10F, 1F));
        PartDefinition toe_r = foot_r.addOrReplaceChild("toe_r",
                CubeListBuilder.create()
                        .texOffs(64, 60)
                        .addBox(-5F, -1F, -3F, 2F, 3F, 3F)
                        .texOffs(142, 62)
                        .addBox(-3F, -1F, -3F, 2F, 3F, 3F)
                        .texOffs(152, 62)
                        .addBox(-1F, -1F, -3F, 2F, 3F, 3F)
                        .texOffs(182, 62)
                        .addBox(1F, -1F, -3F, 2F, 3F, 3F),
                PartPose.offset(0F, 3F, -8F));
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(BlackguardTitan entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        resetPose();

        float ageSeconds = ageInTicks / 20.0F;

        Clip idle = CLIPS.get("idle");
        if (idle != null) {
            applyClip(idle, ageSeconds, 1.0F);
        }

        // 走路：只靠 limbSwingAmount 当权重时，0.22 速度的重甲怪常常只有 0.2~0.3，
        // 腿会按 1/4 幅度混进 idle 的 ±1.6° 微动里，看起来就是"腿不动、整体滑行"。
        // 这里再用实体水平速度兜底，并把权重放大到可读幅度，保证一走就看得见。
        float horizontalSpeed = (float) entity.getDeltaMovement().horizontalDistance();
        float move = Mth.clamp(Math.max(limbSwingAmount, horizontalSpeed * 20.0F), 0.0F, 1.0F);
        float gaitWeight = Mth.clamp(move * 2.0F, 0.0F, 1.0F);

        Clip walk = CLIPS.get("walk");
        if (walk != null && move > 0.02F) {
            float phase;
            if (limbSwingAmount > 0.05F) {
                phase = Mth.positiveModulo(limbSwing, TWO_PI) / TWO_PI;
            } else {
                // 相位兜底：walkAnimation 没推进但实体确实在位移时，用时间驱动循环，
                // 避免腿僵在某一帧。1.4 秒一圈接近该 clip 的自有长度。
                phase = Mth.positiveModulo(ageSeconds / walk.length, 1.0F);
            }
            applyClip(walk, phase * walk.length, gaitWeight, 1.3F);
        }

        // 攻击：swingProgress 0..1 线性映射到整段 attack；快速淡入避免起手跳变。
        float swing = Mth.clamp(this.swingProgress, 0.0F, 1.0F);
        if (swing > 0.0F && swing < 1.0F) {
            Clip attack = CLIPS.get("attack");
            if (attack != null) {
                float weight = Mth.clamp(swing * 8.0F, 0.0F, 1.0F);
                applyClip(attack, swing * attack.length, weight);
            }
        }

        this.head.yRot += netHeadYaw * DEG * 0.15F;
        this.head.xRot += headPitch * DEG * 0.10F;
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
        applyClip(clip, time, weight, 1.0F);
    }

    private void applyClip(Clip clip, float time, float weight, float rotScale) {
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
                float x = rotation[0] * DEG * rotScale;
                float y = rotation[1] * DEG * rotScale;
                float z = rotation[2] * DEG * rotScale;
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
        try (InputStream input = BlackguardTitanModel.class.getResourceAsStream(ANIMATION_RESOURCE)) {
            if (input == null) {
                throw new IllegalStateException("缺少 skeleton 动画资源: " + ANIMATION_RESOURCE);
            }
            JsonObject rootJson = JsonParser.parseReader(
                    new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject animations = rootJson.getAsJsonObject("animations");
            for (Map.Entry<String, JsonElement> entry : animations.entrySet()) {
                JsonObject object = entry.getValue().getAsJsonObject();
                Clip clip = new Clip();
                clip.length = object.has("animation_length")
                        ? object.get("animation_length").getAsFloat() : 0.0F;
                JsonElement loop = object.get("loop");
                clip.loop = loop != null && loop.isJsonPrimitive() && loop.getAsBoolean();

                JsonObject bonesJson = object.getAsJsonObject("bones");
                for (Map.Entry<String, JsonElement> boneEntry : bonesJson.entrySet()) {
                    JsonObject boneObject = boneEntry.getValue().getAsJsonObject();
                    Channel channel = new Channel();
                    readKeyFrames(boneObject, "rotation", channel.rotation);
                    readKeyFrames(boneObject, "position", channel.position);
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
            JsonElement element = entry.getValue();
            JsonArray array = null;
            if (element.isJsonArray()) {
                array = element.getAsJsonArray();
            } else if (element.isJsonObject() && element.getAsJsonObject().has("post")
                    && element.getAsJsonObject().get("post").isJsonArray()) {
                array = element.getAsJsonObject().getAsJsonArray("post");
            }
            if (array == null) {
                continue;
            }
            float[] value = new float[3];
            for (int i = 0; i < Math.min(3, array.size()); i++) {
                value[i] = array.get(i).getAsFloat();
            }
            output.add(new KeyFrame(Float.parseFloat(entry.getKey()), value));
        }
        output.sort((a, b) -> Float.compare(a.time, b.time));
    }
}
