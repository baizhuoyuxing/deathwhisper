package com.lrpe.deathwhisper.client.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.lrpe.deathwhisper.undead.WraithArcher;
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
 * 游魂射手（wraith）模型：由桌面 `亡语/wraith` 的 Bedrock geo 转换
 * （21 骨 / 256x256）。
 *
 * <p>模型没有腿，是悬浮幽魂：静止播 idle，移动混入 float，攻击播完整 shoot，
 * 死亡播 death。动画数据在运行时从
 * `/assets/deathwhisper/animations/wraith.animation.json` 采样。
 */
public class WraithArcherModel extends HierarchicalModel<WraithArcher> {

    private static final float DEG = Mth.DEG_TO_RAD;
    private static final String ANIMATION_RESOURCE =
            "/assets/deathwhisper/animations/wraith.animation.json";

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
    private final ModelPart body;
    private final ModelPart abdomen;
    private final ModelPart chest;
    private final ModelPart neck;
    private final ModelPart head;
    private final ModelPart jaw;
    private final ModelPart arm_l;
    private final ModelPart fore_l;
    private final ModelPart hand_l;
    private final ModelPart bow;
    private final ModelPart str_top;
    private final ModelPart str_bot;
    private final ModelPart wisp_up;
    private final ModelPart wisp_dn;
    private final ModelPart arm_r;
    private final ModelPart fore_r;
    private final ModelPart hand_r;
    private final ModelPart tail_1;
    private final ModelPart tail_2;
    private final ModelPart tail_3;

    private static final String[] BONE_ORDER = {"root", "body", "abdomen", "chest", "neck", "head", "jaw", "arm_l", "fore_l", "hand_l", "bow", "str_top", "str_bot", "wisp_up", "wisp_dn", "arm_r", "fore_r", "hand_r", "tail_1", "tail_2", "tail_3"};

    private final ModelPart[] poseParts;
    private final float[][] basePosition;
    private final Map<String, Integer> boneIndex = new HashMap<>();

    /** 渲染器每帧写入的射击进度 0..1（对应 3 秒 shoot 动画）。 */
    public float shootProgress;

    /** 渲染器每帧写入的死亡进度 0..1。 */
    public float deathProgress;

    public WraithArcherModel(ModelPart root) {
        this.root = root;
        this.body = this.root.getChild("body");
        this.abdomen = body.getChild("abdomen");
        this.chest = abdomen.getChild("chest");
        this.neck = chest.getChild("neck");
        this.head = neck.getChild("head");
        this.jaw = head.getChild("jaw");
        this.arm_l = chest.getChild("arm_l");
        this.fore_l = arm_l.getChild("fore_l");
        this.hand_l = fore_l.getChild("hand_l");
        this.bow = hand_l.getChild("bow");
        this.str_top = bow.getChild("str_top");
        this.str_bot = bow.getChild("str_bot");
        this.wisp_up = bow.getChild("wisp_up");
        this.wisp_dn = bow.getChild("wisp_dn");
        this.arm_r = chest.getChild("arm_r");
        this.fore_r = arm_r.getChild("fore_r");
        this.hand_r = fore_r.getChild("hand_r");
        this.tail_1 = body.getChild("tail_1");
        this.tail_2 = tail_1.getChild("tail_2");
        this.tail_3 = tail_2.getChild("tail_3");

        this.poseParts = new ModelPart[] {this.root, this.body, this.abdomen, this.chest, this.neck, this.head, this.jaw, this.arm_l, this.fore_l, this.hand_l, this.bow, this.str_top, this.str_bot, this.wisp_up, this.wisp_dn, this.arm_r, this.fore_r, this.hand_r, this.tail_1, this.tail_2, this.tail_3};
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
        PartDefinition body = mesh.getRoot().addOrReplaceChild("body",
                CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(-7F, -4F, -5F, 14F, 8F, 10F)
                        .texOffs(48, 0)
                        .addBox(-8F, 3F, -6F, 16F, 2F, 12F),
                PartPose.offset(0F, 4F, 0F));
        PartDefinition abdomen = body.addOrReplaceChild("abdomen",
                CubeListBuilder.create()
                        .texOffs(104, 0)
                        .addBox(-6F, -4F, -4F, 12F, 8F, 8F)
                        .texOffs(144, 0)
                        .addBox(-2F, -4F, 3F, 4F, 8F, 3F)
                        .texOffs(158, 0)
                        .addBox(-5F, -1F, -6F, 10F, 6F, 3F),
                PartPose.offset(0F, -6F, 0F));
        PartDefinition chest = abdomen.addOrReplaceChild("chest",
                CubeListBuilder.create()
                        .texOffs(184, 0)
                        .addBox(-7F, -7F, -6F, 14F, 10F, 10F)
                        .texOffs(232, 0)
                        .addBox(-2F, -5F, -8F, 4F, 7F, 2F)
                        .texOffs(158, 9)
                        .addBox(-3F, -4F, -9F, 6F, 4F, 2F)
                        .texOffs(232, 9)
                        .addBox(-3F, -2F, 3F, 6F, 3F, 3F)
                        .texOffs(48, 14)
                        .addBox(-10F, -2F, -1F, 3F, 4F, 5F)
                        .texOffs(48, 14)
                        .addBox(7F, -2F, -1F, 3F, 4F, 5F)
                        .texOffs(174, 9)
                        .addBox(-8F, 0F, -8F, 3F, 3F, 2F)
                        .texOffs(174, 9)
                        .addBox(5F, 0F, -8F, 3F, 3F, 2F)
                        .texOffs(232, 9)
                        .addBox(-3F, -5F, 2F, 6F, 3F, 3F)
                        .texOffs(48, 14)
                        .addBox(-10F, -5F, -2F, 3F, 4F, 5F)
                        .texOffs(64, 14)
                        .addBox(7F, -5F, -2F, 3F, 4F, 5F)
                        .texOffs(174, 9)
                        .addBox(-8F, -3F, -9F, 3F, 3F, 2F)
                        .texOffs(144, 11)
                        .addBox(5F, -3F, -9F, 3F, 3F, 2F)
                        .texOffs(80, 14)
                        .addBox(-13F, -7F, -3F, 5F, 4F, 6F)
                        .texOffs(80, 14)
                        .addBox(8F, -7F, -3F, 5F, 4F, 6F)
                        .texOffs(102, 16)
                        .addBox(-6F, -9F, -4F, 12F, 3F, 8F)
                        .texOffs(154, 15)
                        .addBox(-14F, -5F, -4F, 5F, 6F, 7F)
                        .texOffs(154, 15)
                        .addBox(9F, -5F, -4F, 5F, 6F, 7F),
                PartPose.offset(0F, -5F, 0F));
        PartDefinition neck = chest.addOrReplaceChild("neck",
                CubeListBuilder.create()
                        .texOffs(232, 15)
                        .addBox(-2F, -2F, -2F, 4F, 4F, 4F),
                PartPose.offset(0F, -7F, 0F));
        PartDefinition head = neck.addOrReplaceChild("head",
                CubeListBuilder.create()
                        .texOffs(0, 18)
                        .addBox(-6F, -8F, -6F, 12F, 8F, 11F)
                        .texOffs(178, 20)
                        .addBox(-6F, -8F, -7F, 12F, 2F, 1F)
                        .texOffs(178, 23)
                        .addBox(-7F, -10F, 4F, 14F, 11F, 5F)
                        .texOffs(216, 20)
                        .addBox(-9F, -9F, -5F, 3F, 5F, 4F)
                        .texOffs(216, 20)
                        .addBox(6F, -9F, -5F, 3F, 5F, 4F),
                PartPose.offset(0F, -2F, -1F));
        PartDefinition jaw = head.addOrReplaceChild("jaw",
                CubeListBuilder.create()
                        .texOffs(46, 23)
                        .addBox(-4F, 0F, -7F, 8F, 3F, 5F),
                PartPose.offset(0F, -3F, 0F));
        PartDefinition arm_l = chest.addOrReplaceChild("arm_l",
                CubeListBuilder.create()
                        .texOffs(230, 23)
                        .addBox(-2F, -2F, -2F, 4F, 14F, 4F),
                PartPose.offset(-10F, -5F, 0F));
        PartDefinition fore_l = arm_l.addOrReplaceChild("fore_l",
                CubeListBuilder.create()
                        .texOffs(72, 24)
                        .addBox(-2F, -2F, -3F, 4F, 4F, 6F)
                        .texOffs(92, 27)
                        .addBox(-1F, -1F, -2F, 3F, 11F, 4F)
                        .texOffs(106, 27)
                        .addBox(-3F, 2F, -3F, 4F, 7F, 6F),
                PartPose.offset(0F, 12F, 0F));
        PartDefinition hand_l = fore_l.addOrReplaceChild("hand_l",
                CubeListBuilder.create()
                        .texOffs(126, 27)
                        .addBox(-3F, -2F, -3F, 4F, 6F, 6F),
                PartPose.offset(1F, 10F, 0F));
        PartDefinition bow = hand_l.addOrReplaceChild("bow",
                CubeListBuilder.create()
                        .texOffs(146, 28)
                        .addBox(-2F, -4F, -1F, 3F, 8F, 3F)
                        .texOffs(158, 28)
                        .addBox(-3F, -2F, -2F, 5F, 4F, 5F)
                        .texOffs(216, 29)
                        .addBox(-2F, -7F, -1F, 3F, 3F, 3F)
                        .texOffs(46, 31)
                        .addBox(-2F, -10F, 1F, 3F, 3F, 3F)
                        .texOffs(246, 23)
                        .addBox(-2F, -12F, 2F, 3F, 2F, 2F)
                        .texOffs(216, 29)
                        .addBox(-2F, 4F, -1F, 3F, 3F, 3F)
                        .texOffs(46, 31)
                        .addBox(-2F, 7F, 1F, 3F, 3F, 3F)
                        .texOffs(246, 23)
                        .addBox(-2F, 10F, 2F, 3F, 2F, 2F),
                PartPose.offset(-1F, 0F, -4F));
        PartDefinition str_top = bow.addOrReplaceChild("str_top",
                CubeListBuilder.create()
                        .texOffs(246, 27)
                        .addBox(-1F, 0F, 0F, 1F, 11F, 1F),
                PartPose.offset(0F, -11F, 4F));
        PartDefinition str_bot = bow.addOrReplaceChild("str_bot",
                CubeListBuilder.create()
                        .texOffs(246, 27)
                        .addBox(0F, -11F, 0F, 1F, 11F, 1F),
                PartPose.offset(0F, 11F, 4F));
        PartDefinition wisp_up = bow.addOrReplaceChild("wisp_up",
                CubeListBuilder.create()
                        .texOffs(58, 31)
                        .addBox(-2F, -1F, -8F, 3F, 3F, 3F)
                        .texOffs(70, 34)
                        .addBox(-1F, -3F, -7F, 2F, 2F, 2F),
                PartPose.offset(0F, -12F, 4F));
        PartDefinition wisp_dn = bow.addOrReplaceChild("wisp_dn",
                CubeListBuilder.create()
                        .texOffs(58, 31)
                        .addBox(-2F, -4F, -8F, 3F, 3F, 3F)
                        .texOffs(70, 34)
                        .addBox(-1F, -1F, -7F, 2F, 2F, 2F),
                PartPose.offset(0F, 12F, 4F));
        PartDefinition arm_r = chest.addOrReplaceChild("arm_r",
                CubeListBuilder.create()
                        .texOffs(230, 23)
                        .addBox(-2F, -2F, -2F, 4F, 14F, 4F),
                PartPose.offset(10F, -5F, 0F));
        PartDefinition fore_r = arm_r.addOrReplaceChild("fore_r",
                CubeListBuilder.create()
                        .texOffs(72, 24)
                        .addBox(-2F, -2F, -3F, 4F, 4F, 6F)
                        .texOffs(92, 27)
                        .addBox(-2F, -1F, -2F, 3F, 11F, 4F)
                        .texOffs(106, 27)
                        .addBox(-1F, 2F, -3F, 4F, 7F, 6F),
                PartPose.offset(0F, 12F, 0F));
        PartDefinition hand_r = fore_r.addOrReplaceChild("hand_r",
                CubeListBuilder.create()
                        .texOffs(126, 27)
                        .addBox(-1F, -2F, -3F, 4F, 6F, 6F),
                PartPose.offset(-1F, 10F, 0F));
        PartDefinition tail_1 = body.addOrReplaceChild("tail_1",
                CubeListBuilder.create()
                        .texOffs(0, 37)
                        .addBox(-8F, -4F, -5F, 16F, 7F, 10F)
                        .texOffs(52, 38)
                        .addBox(-8F, 1F, -4F, 4F, 5F, 8F)
                        .texOffs(52, 38)
                        .addBox(4F, 1F, -4F, 4F, 5F, 8F)
                        .texOffs(158, 37)
                        .addBox(-2F, 1F, 0F, 4F, 6F, 4F),
                PartPose.offset(0F, 4F, 0F));
        PartDefinition tail_2 = tail_1.addOrReplaceChild("tail_2",
                CubeListBuilder.create()
                        .texOffs(76, 38)
                        .addBox(-7F, -4F, -3F, 3F, 9F, 5F)
                        .texOffs(126, 39)
                        .addBox(-2F, -3F, 0F, 5F, 8F, 5F)
                        .texOffs(174, 39)
                        .addBox(4F, -4F, -2F, 3F, 9F, 5F),
                PartPose.offset(0F, 7F, 0F));
        PartDefinition tail_3 = tail_2.addOrReplaceChild("tail_3",
                CubeListBuilder.create()
                        .texOffs(190, 39)
                        .addBox(-7F, -1F, -3F, 3F, 5F, 5F)
                        .texOffs(206, 39)
                        .addBox(-2F, -1F, 0F, 5F, 5F, 5F)
                        .texOffs(106, 40)
                        .addBox(4F, -1F, -2F, 3F, 3F, 5F),
                PartPose.offset(0F, 5F, 0F));
        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(WraithArcher entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        resetPose();

        if (this.deathProgress > 0.0F) {
            Clip death = CLIPS.get("death");
            if (death != null) {
                applyClip(death, this.deathProgress * death.length, 1.0F);
            }
            return;
        }

        float move = Mth.clamp(limbSwingAmount, 0.0F, 1.0F);
        float ageSeconds = ageInTicks / 20.0F;

        Clip idle = CLIPS.get("idle");
        if (idle != null) {
            applyClip(idle, ageSeconds, 1.0F);
        }

        // 没有走路动画：移动时在 idle 上混入悬浮起伏 float。
        Clip floating = CLIPS.get("float");
        if (floating != null && move > 0.001F) {
            applyClip(floating, ageSeconds, move);
        }

        float shoot = Mth.clamp(this.shootProgress, 0.0F, 1.0F);
        if (shoot > 0.0F) {
            Clip shootClip = CLIPS.get("shoot");
            if (shootClip != null) {
                float fadeIn = Mth.clamp(shoot * 8.0F, 0.0F, 1.0F);
                float fadeOut = Mth.clamp((1.0F - shoot) * 5.0F, 0.0F, 1.0F);
                float weight = Math.min(fadeIn, fadeOut);
                applyClip(shootClip, shoot * shootClip.length, weight);
            }
        }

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
        try (InputStream input = WraithArcherModel.class.getResourceAsStream(ANIMATION_RESOURCE)) {
            if (input == null) {
                throw new IllegalStateException("缺少 wraith 动画资源: " + ANIMATION_RESOURCE);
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
