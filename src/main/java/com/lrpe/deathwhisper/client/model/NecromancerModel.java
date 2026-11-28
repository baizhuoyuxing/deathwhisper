package com.lrpe.deathwhisper.client.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.lrpe.deathwhisper.undead.Necromancer;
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
 * 亡灵法师（lich）模型：由桌面 `亡语/lich` 的 Bedrock geo 转换
 * （19 骨 / 256x256 / 147 箱体）。
 *
 * <p>长袍悬垂的巫妖：静止循环 idle（呼吸/转头/袍摆），施法时按渲染器写入的
 * castProgress 0..1 叠加一次性 cast 动画。动画在运行时从
 * `/assets/deathwhisper/animations/necromancer.animation.json` 采样。
 */
public class NecromancerModel extends HierarchicalModel<Necromancer> {

    private static final float DEG = Mth.DEG_TO_RAD;
    private static final String ANIMATION_RESOURCE =
            "/assets/deathwhisper/animations/necromancer.animation.json";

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
    private final ModelPart crown;
    private final ModelPart arm_l;
    private final ModelPart fore_l;
    private final ModelPart hand_l;
    private final ModelPart arm_r;
    private final ModelPart fore_r;
    private final ModelPart hand_r;
    private final ModelPart staff;
    private final ModelPart robe;
    private final ModelPart cape;

    private static final String[] BONE_ORDER = {"root", "pelvis", "lumbar", "thoracic", "chest", "cage", "neck", "head", "jaw", "crown", "arm_l", "fore_l", "hand_l", "arm_r", "fore_r", "hand_r", "staff", "robe", "cape"};

    private final ModelPart[] poseParts;
    private final float[][] basePosition;
    private final Map<String, Integer> boneIndex = new HashMap<>();

    /** 渲染器每帧写入的施法进度 0..1（实体 getCastTicks 已归一化）。 */
    public float castProgress;

    public NecromancerModel(ModelPart root) {
        this.root = root;
        this.pelvis = this.root.getChild("pelvis");
        this.lumbar = pelvis.getChild("lumbar");
        this.thoracic = lumbar.getChild("thoracic");
        this.chest = thoracic.getChild("chest");
        this.cage = chest.getChild("cage");
        this.neck = chest.getChild("neck");
        this.head = neck.getChild("head");
        this.jaw = head.getChild("jaw");
        this.crown = head.getChild("crown");
        this.arm_l = chest.getChild("arm_l");
        this.fore_l = arm_l.getChild("fore_l");
        this.hand_l = fore_l.getChild("hand_l");
        this.arm_r = chest.getChild("arm_r");
        this.fore_r = arm_r.getChild("fore_r");
        this.hand_r = fore_r.getChild("hand_r");
        this.staff = hand_r.getChild("staff");
        this.robe = pelvis.getChild("robe");
        this.cape = chest.getChild("cape");

        this.poseParts = new ModelPart[] {this.root, this.pelvis, this.lumbar, this.thoracic, this.chest, this.cage, this.neck, this.head, this.jaw, this.crown, this.arm_l, this.fore_l, this.hand_l, this.arm_r, this.fore_r, this.hand_r, this.staff, this.robe, this.cape};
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
                        .addBox(-7F, -6F, -4F, 14F, 12F, 7F)
                        .texOffs(42, 0)
                        .addBox(-12F, -10F, -3F, 5F, 12F, 6F)
                        .texOffs(42, 0)
                        .addBox(7F, -10F, -3F, 5F, 12F, 6F)
                        .texOffs(64, 0)
                        .addBox(-3F, 0F, 0F, 6F, 8F, 4F)
                        .texOffs(84, 0)
                        .addBox(-5F, 2F, -6F, 10F, 6F, 3F)
                        .texOffs(110, 0)
                        .addBox(-1F, 6F, 1F, 2F, 6F, 2F),
                PartPose.offset(0F, -24F, 6F));
        PartDefinition lumbar = pelvis.addOrReplaceChild("lumbar",
                CubeListBuilder.create()
                        .texOffs(118, 0)
                        .addBox(-3F, -4F, -1F, 6F, 4F, 4F)
                        .texOffs(118, 0)
                        .addBox(-3F, -8F, 0F, 6F, 4F, 4F)
                        .texOffs(138, 0)
                        .addBox(-1F, -8F, 3F, 2F, 8F, 2F),
                PartPose.offset(0F, -8F, 0F));
        PartDefinition thoracic = lumbar.addOrReplaceChild("thoracic",
                CubeListBuilder.create()
                        .texOffs(118, 0)
                        .addBox(-3F, -4F, 0F, 6F, 4F, 4F)
                        .texOffs(118, 0)
                        .addBox(-3F, -8F, -1F, 6F, 4F, 4F)
                        .texOffs(146, 0)
                        .addBox(-2F, -8F, 2F, 4F, 10F, 2F)
                        .texOffs(158, 0)
                        .addBox(-7F, 6F, -1F, 5F, 2F, 3F)
                        .texOffs(158, 0)
                        .addBox(2F, 6F, -1F, 5F, 2F, 3F),
                PartPose.offset(0F, -8F, 0F));
        PartDefinition chest = thoracic.addOrReplaceChild("chest",
                CubeListBuilder.create()
                        .texOffs(174, 0)
                        .addBox(-3F, -6F, -1F, 6F, 6F, 4F)
                        .texOffs(194, 0)
                        .addBox(-13F, -6F, 0F, 9F, 8F, 7F)
                        .texOffs(194, 0)
                        .addBox(4F, -6F, 0F, 9F, 8F, 7F)
                        .texOffs(226, 0)
                        .addBox(-11F, -5F, -8F, 9F, 3F, 2F)
                        .texOffs(226, 0)
                        .addBox(2F, -5F, -8F, 9F, 3F, 2F)
                        .texOffs(158, 5)
                        .addBox(-15F, -5F, -5F, 3F, 4F, 3F)
                        .texOffs(158, 5)
                        .addBox(12F, -5F, -5F, 3F, 4F, 3F)
                        .texOffs(226, 5)
                        .addBox(-16F, -5F, -6F, 4F, 6F, 5F)
                        .texOffs(226, 5)
                        .addBox(12F, -5F, -6F, 4F, 6F, 5F)
                        .texOffs(84, 9)
                        .addBox(-18F, -12F, -9F, 9F, 8F, 11F)
                        .texOffs(84, 9)
                        .addBox(9F, -12F, -9F, 9F, 8F, 11F)
                        .texOffs(124, 12)
                        .addBox(-18F, -13F, -9F, 9F, 2F, 11F)
                        .texOffs(124, 12)
                        .addBox(9F, -13F, -9F, 9F, 2F, 11F)
                        .texOffs(170, 10)
                        .addBox(-20F, -12F, -13F, 5F, 6F, 5F)
                        .texOffs(64, 12)
                        .addBox(-19F, -6F, -13F, 3F, 2F, 4F),
                PartPose.offset(0F, -8F, 0F));
        PartDefinition chest_r0 = chest.addOrReplaceChild("chest_r0",
                CubeListBuilder.create()
                        .texOffs(248, 0)
                        .addBox(-1F, -1F, -1F, 2F, 2F, 2F),
                PartPose.offsetAndRotation(-17F, -5F, -8F, 0F, 0.7854F, 0F));
        PartDefinition chest_r1 = chest.addOrReplaceChild("chest_r1",
                CubeListBuilder.create()
                        .texOffs(248, 0)
                        .addBox(-1F, -1F, -1F, 2F, 2F, 2F),
                PartPose.offsetAndRotation(17F, -5F, -8F, 0F, -0.7854F, 0F));
        PartDefinition cage = chest.addOrReplaceChild("cage",
                CubeListBuilder.create()
                        .texOffs(190, 15)
                        .addBox(-2F, -6F, -9F, 4F, 18F, 3F)
                        .texOffs(204, 15)
                        .addBox(-11F, -6F, 2F, 8F, 2F, 2F)
                        .texOffs(224, 16)
                        .addBox(-12F, -6F, -1F, 3F, 2F, 5F)
                        .texOffs(240, 16)
                        .addBox(-11F, -6F, -3F, 6F, 2F, 2F)
                        .texOffs(204, 15)
                        .addBox(3F, -6F, 2F, 8F, 2F, 2F)
                        .texOffs(224, 16)
                        .addBox(9F, -6F, -1F, 3F, 2F, 5F)
                        .texOffs(240, 16)
                        .addBox(5F, -6F, -3F, 6F, 2F, 2F)
                        .texOffs(204, 15)
                        .addBox(-11F, -2F, 1F, 8F, 2F, 2F)
                        .texOffs(224, 16)
                        .addBox(-12F, -2F, -2F, 3F, 2F, 5F)
                        .texOffs(240, 16)
                        .addBox(-11F, -2F, -4F, 6F, 2F, 2F)
                        .texOffs(42, 18)
                        .addBox(3F, -2F, 1F, 8F, 2F, 2F)
                        .texOffs(62, 18)
                        .addBox(9F, -2F, -2F, 3F, 2F, 5F)
                        .texOffs(0, 19)
                        .addBox(5F, -2F, -4F, 6F, 2F, 2F)
                        .texOffs(204, 15)
                        .addBox(-11F, 2F, 0F, 8F, 2F, 2F)
                        .texOffs(224, 16)
                        .addBox(-12F, 2F, -3F, 3F, 2F, 5F)
                        .texOffs(240, 16)
                        .addBox(-11F, 2F, -5F, 6F, 2F, 2F)
                        .texOffs(16, 19)
                        .addBox(3F, 2F, 0F, 8F, 2F, 2F)
                        .texOffs(204, 19)
                        .addBox(9F, 2F, -3F, 3F, 2F, 5F)
                        .texOffs(240, 20)
                        .addBox(5F, 2F, -5F, 6F, 2F, 2F)
                        .texOffs(204, 15)
                        .addBox(-11F, 6F, -1F, 8F, 2F, 2F)
                        .texOffs(224, 16)
                        .addBox(-12F, 6F, -4F, 3F, 2F, 5F)
                        .texOffs(240, 16)
                        .addBox(-11F, 6F, -6F, 6F, 2F, 2F)
                        .texOffs(164, 21)
                        .addBox(3F, 6F, -1F, 8F, 2F, 2F)
                        .texOffs(36, 22)
                        .addBox(9F, 6F, -4F, 3F, 2F, 5F)
                        .texOffs(0, 23)
                        .addBox(5F, 6F, -6F, 6F, 2F, 2F)
                        .texOffs(204, 15)
                        .addBox(-11F, 10F, -2F, 8F, 2F, 2F)
                        .texOffs(224, 16)
                        .addBox(-12F, 10F, -5F, 3F, 2F, 5F)
                        .texOffs(240, 16)
                        .addBox(-11F, 10F, -7F, 6F, 2F, 2F)
                        .texOffs(16, 23)
                        .addBox(3F, 10F, -2F, 8F, 2F, 2F)
                        .texOffs(220, 23)
                        .addBox(9F, 10F, -5F, 3F, 2F, 5F)
                        .texOffs(236, 24)
                        .addBox(5F, 10F, -7F, 6F, 2F, 2F),
                PartPose.offset(0F, 0F, 0F));
        PartDefinition neck = chest.addOrReplaceChild("neck",
                CubeListBuilder.create()
                        .texOffs(118, 0)
                        .addBox(-3F, -4F, -2F, 6F, 4F, 4F)
                        .texOffs(52, 25)
                        .addBox(-2F, -7F, -2F, 4F, 3F, 3F)
                        .texOffs(66, 25)
                        .addBox(-1F, -6F, -5F, 2F, 6F, 3F)
                        .texOffs(124, 25)
                        .addBox(-5F, -3F, -4F, 10F, 3F, 3F)
                        .texOffs(150, 25)
                        .addBox(-7F, -6F, 6F, 14F, 6F, 3F),
                PartPose.offset(0F, -6F, -1F));
        PartDefinition head = neck.addOrReplaceChild("head",
                CubeListBuilder.create()
                        .texOffs(0, 31)
                        .addBox(-8F, -12F, -6F, 16F, 12F, 12F)
                        .texOffs(76, 28)
                        .addBox(-6F, -9F, 6F, 12F, 7F, 2F)
                        .texOffs(204, 30)
                        .addBox(-8F, -6F, -9F, 16F, 2F, 5F)
                        .texOffs(104, 28)
                        .addBox(-1F, -8F, -10F, 2F, 4F, 2F)
                        .texOffs(112, 31)
                        .addBox(-7F, -2F, -8F, 14F, 4F, 3F)
                        .texOffs(56, 34)
                        .addBox(-9F, -3F, -8F, 2F, 5F, 4F)
                        .texOffs(56, 34)
                        .addBox(7F, -3F, -8F, 2F, 5F, 4F)
                        .texOffs(246, 28)
                        .addBox(-3F, -4F, -9F, 2F, 4F, 3F)
                        .texOffs(246, 28)
                        .addBox(1F, -4F, -9F, 2F, 4F, 3F)
                        .texOffs(146, 34)
                        .addBox(-6F, 0F, -10F, 12F, 2F, 2F)
                        .texOffs(174, 34)
                        .addBox(-9F, -10F, -4F, 1F, 6F, 7F)
                        .texOffs(174, 34)
                        .addBox(8F, -10F, -4F, 1F, 6F, 7F),
                PartPose.offset(0F, -6F, 0F));
        PartDefinition jaw = head.addOrReplaceChild("jaw",
                CubeListBuilder.create()
                        .texOffs(68, 37)
                        .addBox(-6F, 2F, -5F, 12F, 4F, 4F)
                        .texOffs(190, 37)
                        .addBox(-4F, 3F, -7F, 8F, 3F, 2F)
                        .texOffs(146, 34)
                        .addBox(-6F, 2F, -7F, 12F, 2F, 2F)
                        .texOffs(246, 35)
                        .addBox(-7F, -3F, -2F, 2F, 7F, 3F)
                        .texOffs(246, 35)
                        .addBox(5F, -3F, -2F, 2F, 7F, 3F),
                PartPose.offset(0F, 0F, -3F));
        PartDefinition crown = head.addOrReplaceChild("crown",
                CubeListBuilder.create()
                        .texOffs(100, 38)
                        .addBox(-8F, -4F, -10F, 16F, 6F, 4F)
                        .texOffs(210, 37)
                        .addBox(-9F, -4F, -6F, 1F, 6F, 13F)
                        .texOffs(210, 37)
                        .addBox(8F, -4F, -6F, 1F, 6F, 13F)
                        .texOffs(56, 45)
                        .addBox(-8F, -4F, 7F, 16F, 6F, 2F)
                        .texOffs(140, 47)
                        .addBox(-8F, -6F, -10F, 16F, 3F, 19F)
                        .texOffs(238, 45)
                        .addBox(-2F, -3F, -12F, 4F, 4F, 2F)
                        .texOffs(92, 48)
                        .addBox(-2F, -16F, -2F, 4F, 12F, 4F)
                        .texOffs(108, 48)
                        .addBox(-6F, -11F, -2F, 3F, 7F, 3F)
                        .texOffs(108, 48)
                        .addBox(3F, -11F, -2F, 3F, 7F, 3F)
                        .texOffs(120, 48)
                        .addBox(-9F, -9F, -2F, 3F, 5F, 3F)
                        .texOffs(120, 48)
                        .addBox(6F, -9F, -2F, 3F, 5F, 3F)
                        .texOffs(238, 51)
                        .addBox(-2F, -13F, 5F, 4F, 9F, 4F),
                PartPose.offset(0F, -8F, 0F));
        PartDefinition arm_l = chest.addOrReplaceChild("arm_l",
                CubeListBuilder.create()
                        .texOffs(56, 53)
                        .addBox(-2F, 0F, -2F, 4F, 17F, 4F)
                        .texOffs(72, 53)
                        .addBox(-2F, 13F, 1F, 3F, 4F, 3F),
                PartPose.offset(-15F, -5F, -3F));
        PartDefinition arm_l_r0 = arm_l.addOrReplaceChild("arm_l_r0",
                CubeListBuilder.create()
                        .texOffs(132, 48)
                        .addBox(-1F, -1F, -1F, 2F, 2F, 2F),
                PartPose.offsetAndRotation(-1F, 16F, -3F, 0.7854F, 0F, 0F));
        PartDefinition fore_l = arm_l.addOrReplaceChild("fore_l",
                CubeListBuilder.create()
                        .texOffs(0, 55)
                        .addBox(-2F, 0F, -3F, 4F, 12F, 4F)
                        .texOffs(132, 52)
                        .addBox(0F, 1F, 1F, 2F, 9F, 2F)
                        .texOffs(16, 55)
                        .addBox(-3F, 2F, -4F, 6F, 8F, 8F)
                        .texOffs(210, 56)
                        .addBox(-3F, 1F, -4F, 6F, 2F, 8F),
                PartPose.offset(0F, 17F, 0F));
        PartDefinition hand_l = fore_l.addOrReplaceChild("hand_l",
                CubeListBuilder.create()
                        .texOffs(108, 58)
                        .addBox(-2F, 0F, -3F, 4F, 4F, 4F)
                        .texOffs(72, 64)
                        .addBox(-4F, 4F, -7F, 8F, 8F, 7F),
                PartPose.offset(0F, 12F, 0F));
        PartDefinition arm_r = chest.addOrReplaceChild("arm_r",
                CubeListBuilder.create()
                        .texOffs(56, 53)
                        .addBox(-2F, 0F, -2F, 4F, 17F, 4F)
                        .texOffs(72, 53)
                        .addBox(-1F, 13F, 1F, 3F, 4F, 3F),
                PartPose.offset(15F, -5F, -3F));
        PartDefinition arm_r_r0 = arm_r.addOrReplaceChild("arm_r_r0",
                CubeListBuilder.create()
                        .texOffs(132, 48)
                        .addBox(-1F, -1F, -1F, 2F, 2F, 2F),
                PartPose.offsetAndRotation(1F, 16F, -3F, 0.7854F, 0F, 0F));
        PartDefinition fore_r = arm_r.addOrReplaceChild("fore_r",
                CubeListBuilder.create()
                        .texOffs(0, 55)
                        .addBox(-2F, 0F, -3F, 4F, 12F, 4F)
                        .texOffs(132, 52)
                        .addBox(-2F, 1F, 1F, 2F, 9F, 2F)
                        .texOffs(16, 55)
                        .addBox(-3F, 2F, -4F, 6F, 8F, 8F)
                        .texOffs(210, 56)
                        .addBox(-3F, 1F, -4F, 6F, 2F, 8F),
                PartPose.offset(0F, 17F, 0F));
        PartDefinition hand_r = fore_r.addOrReplaceChild("hand_r",
                CubeListBuilder.create()
                        .texOffs(108, 58)
                        .addBox(-2F, 0F, -3F, 4F, 4F, 4F)
                        .texOffs(72, 64)
                        .addBox(-4F, 4F, -7F, 8F, 8F, 7F),
                PartPose.offset(0F, 12F, 0F));
        PartDefinition staff = hand_r.addOrReplaceChild("staff",
                CubeListBuilder.create()
                        .texOffs(44, 55)
                        .addBox(-1F, -52F, -2F, 3F, 80F, 3F)
                        .texOffs(238, 64)
                        .addBox(-2F, -6F, -3F, 5F, 8F, 4F)
                        .texOffs(102, 66)
                        .addBox(-2F, 2F, -3F, 5F, 2F, 4F)
                        .texOffs(120, 66)
                        .addBox(-2F, -8F, -3F, 5F, 2F, 4F)
                        .texOffs(210, 66)
                        .addBox(-1F, 24F, 0F, 3F, 12F, 2F)
                        .texOffs(138, 69)
                        .addBox(-2F, -54F, -3F, 5F, 4F, 5F)
                        .texOffs(158, 69)
                        .addBox(-2F, -61F, -3F, 5F, 7F, 5F)
                        .texOffs(220, 66)
                        .addBox(-1F, -54F, -3F, 3F, 2F, 3F)
                        .texOffs(178, 69)
                        .addBox(-1F, -70F, -2F, 3F, 9F, 3F)
                        .texOffs(190, 69)
                        .addBox(-4F, -62F, -2F, 2F, 6F, 3F)
                        .texOffs(190, 69)
                        .addBox(3F, -62F, -2F, 2F, 6F, 3F)
                        .texOffs(0, 71)
                        .addBox(-2F, -67F, -6F, 4F, 4F, 4F),
                PartPose.offset(0F, 8F, -5F));
        PartDefinition staff_r0 = staff.addOrReplaceChild("staff_r0",
                CubeListBuilder.create()
                        .texOffs(210, 66)
                        .addBox(-1F, 0F, -1F, 3F, 12F, 2F),
                PartPose.offsetAndRotation(0F, 24F, -1F, 0.7854F, 0F, 0F));
        PartDefinition robe = pelvis.addOrReplaceChild("robe",
                CubeListBuilder.create()
                        .texOffs(56, 79)
                        .addBox(-10F, 0F, -5F, 20F, 8F, 11F)
                        .texOffs(16, 71)
                        .addBox(-4F, 0F, -7F, 8F, 8F, 3F)
                        .texOffs(220, 71)
                        .addBox(-9F, 0F, -6F, 3F, 8F, 3F)
                        .texOffs(220, 71)
                        .addBox(6F, 0F, -6F, 3F, 8F, 3F)
                        .texOffs(118, 72)
                        .addBox(-4F, 6F, -8F, 8F, 28F, 2F)
                        .texOffs(138, 81)
                        .addBox(-8F, 0F, -5F, 16F, 16F, 11F)
                        .texOffs(192, 82)
                        .addBox(-9F, 14F, -6F, 18F, 16F, 12F)
                        .texOffs(56, 102)
                        .addBox(-11F, 28F, -7F, 22F, 14F, 13F)
                        .texOffs(126, 110)
                        .addBox(-11F, 36F, -8F, 22F, 8F, 14F)
                        .texOffs(0, 82)
                        .addBox(-6F, 42F, -9F, 12F, 6F, 2F)
                        .texOffs(28, 82)
                        .addBox(-11F, 41F, -8F, 4F, 6F, 2F)
                        .texOffs(28, 82)
                        .addBox(7F, 41F, -8F, 4F, 6F, 2F)
                        .texOffs(0, 90)
                        .addBox(-11F, 43F, 2F, 4F, 6F, 4F)
                        .texOffs(0, 90)
                        .addBox(7F, 43F, 2F, 4F, 6F, 4F)
                        .texOffs(16, 90)
                        .addBox(-8F, 4F, -7F, 2F, 8F, 4F)
                        .texOffs(16, 90)
                        .addBox(6F, 4F, -7F, 2F, 8F, 4F),
                PartPose.offset(0F, -6F, -1F));
        PartDefinition cape = chest.addOrReplaceChild("cape",
                CubeListBuilder.create()
                        .texOffs(198, 110)
                        .addBox(-10F, 0F, -1F, 20F, 8F, 5F)
                        .texOffs(198, 123)
                        .addBox(-10F, 6F, 0F, 20F, 10F, 5F)
                        .texOffs(56, 129)
                        .addBox(-11F, 14F, 1F, 22F, 4F, 5F)
                        .texOffs(0, 102)
                        .addBox(-4F, 0F, 4F, 8F, 4F, 3F),
                PartPose.offset(0F, -4F, 6F));
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(Necromancer entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        resetPose();

        float ageSeconds = ageInTicks / 20.0F;

        Clip idle = CLIPS.get("idle");
        if (idle != null) {
            applyClip(idle, ageSeconds, 1.0F);
        }

        float cast = Mth.clamp(this.castProgress, 0.0F, 1.0F);
        if (cast > 0.0F) {
            Clip castClip = CLIPS.get("cast");
            if (castClip != null) {
                // 快速淡入，最后 18% 淡出，避免施法结束瞬间从末帧跳回 idle。
                float fadeIn = Mth.clamp(cast * 10.0F, 0.0F, 1.0F);
                float fadeOut = Mth.clamp((1.0F - cast) / 0.18F, 0.0F, 1.0F);
                float weight = Math.min(fadeIn, fadeOut);
                applyClip(castClip, cast * castClip.length, weight);
            }
        }

        // idle 已包含缓慢转头；这里只保留少量对玩家朝向的跟随。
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
                // Bedrock y 向上，Java ModelPart y 向下。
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
        try (InputStream input = NecromancerModel.class.getResourceAsStream(ANIMATION_RESOURCE)) {
            if (input == null) {
                throw new IllegalStateException("缺少 lich 动画资源: " + ANIMATION_RESOURCE);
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
