package com.lrpe.deathwhisper.client.model.bedrock;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Bedrock 动画播放基类：几何由 {@link BedrockGeoLoader} 在烘焙时生成，这里只负责
 * 按骨骼名把 {@code animations/*.animation.json} 的 rotation / position / scale
 * 关键帧采样到 {@link ModelPart} 上。
 *
 * <p>与旧版各模型类里复制了四遍的实现相比，差别只有两点：
 * 骨骼表是遍历 {@link ModelPart} 树得到的（不再手写 20~50 个字段），
 * 以及多了 Bedrock 的 scale 通道（幽魂射手的弓弦拉伸用到）。
 */
public abstract class BedrockAnimModel<T extends Entity> extends HierarchicalModel<T> {

    protected static final float DEG = Mth.DEG_TO_RAD;
    protected static final float TWO_PI = (float) (Math.PI * 2.0);

    private static final Map<String, Map<String, Clip>> CLIP_CACHE = new HashMap<>();

    protected final ModelPart root;

    /** 骨骼名 → ModelPart。名字取自烘焙时 children 的键，与 geo 里的 bone name 一致。 */
    protected final Map<String, ModelPart> parts = new HashMap<>();

    private final Map<ModelPart, float[]> basePose = new HashMap<>();
    protected final Map<String, Clip> clips;

    protected BedrockAnimModel(ModelPart root, String geoResource, String animationResource) {
        this.root = root;
        for (Map.Entry<String, String[]> entry : BedrockGeoLoader.bonePaths(geoResource).entrySet()) {
            ModelPart part = root;
            boolean found = true;
            for (String step : entry.getValue()) {
                part = part.getChild(step);
                if (part == null) {
                    found = false;
                    break;
                }
            }
            if (!found) {
                continue;
            }
            this.parts.put(entry.getKey(), part);
            this.basePose.put(part, new float[] {part.x, part.y, part.z});
        }
        this.clips = clipCache(animationResource);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    protected ModelPart part(String name) {
        return this.parts.get(name);
    }

    /** 把上一帧的旋转、位移、缩放全部复位到烘焙时的姿态。 */
    protected void resetPose() {
        for (Map.Entry<String, ModelPart> entry : this.parts.entrySet()) {
            ModelPart part = entry.getValue();
            float[] base = this.basePose.get(part);
            part.xRot = 0.0F;
            part.yRot = 0.0F;
            part.zRot = 0.0F;
            part.xScale = 1.0F;
            part.yScale = 1.0F;
            part.zScale = 1.0F;
            part.x = base[0];
            part.y = base[1];
            part.z = base[2];
        }
    }

    protected void applyClip(Clip clip, float time, float weight) {
        applyClip(clip, time, weight, 1.0F, 1.0F);
    }

    protected void applyClip(Clip clip, float time, float weight, float rotScale) {
        applyClip(clip, time, weight, rotScale, 1.0F);
    }

    /**
     * @param weight   0..1 混合权重，1 表示直接覆盖
     * @param rotScale 旋转整体缩放，用来压住夸张幅度
     * @param posScale 位移整体缩放，用来放大跳跃/前扑这类大动作
     */
    protected void applyClip(Clip clip, float time, float weight, float rotScale, float posScale) {
        if (clip == null || weight <= 0.0F) {
            return;
        }
        for (Map.Entry<String, Channel> entry : clip.bones.entrySet()) {
            ModelPart part = this.parts.get(entry.getKey());
            if (part == null) {
                continue;
            }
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
                float[] base = this.basePose.get(part);
                // Bedrock 的 y 向上、Java 的 y 向下，位移的 y 要取反。
                float x = base[0] + position[0] * posScale;
                float y = base[1] - position[1] * posScale;
                float z = base[2] + position[2] * posScale;
                if (weight >= 1.0F) {
                    part.setPos(x, y, z);
                } else {
                    part.x = Mth.lerp(weight, part.x, x);
                    part.y = Mth.lerp(weight, part.y, y);
                    part.z = Mth.lerp(weight, part.z, z);
                }
            }

            float[] scale = sample(channel.scale, time, clip.loop, clip.length);
            if (scale != null) {
                float x = scale[0];
                float y = scale[1];
                float z = scale[2];
                if (weight >= 1.0F) {
                    part.xScale = x;
                    part.yScale = y;
                    part.zScale = z;
                } else {
                    part.xScale = Mth.lerp(weight, part.xScale, x);
                    part.yScale = Mth.lerp(weight, part.yScale, y);
                    part.zScale = Mth.lerp(weight, part.zScale, z);
                }
            }
        }
    }

    private static float[] sample(List<KeyFrame> keys, float time, boolean loop, float length) {
        if (keys == null || keys.isEmpty()) {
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

    private static Map<String, Clip> clipCache(String resource) {
        return CLIP_CACHE.computeIfAbsent(resource, BedrockAnimModel::loadClips);
    }

    private static Map<String, Clip> loadClips(String resource) {
        Map<String, Clip> result = new HashMap<>();
        try (InputStream input = BedrockAnimModel.class.getResourceAsStream(resource)) {
            if (input == null) {
                throw new IllegalStateException("缺少 Bedrock 动画资源: " + resource);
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
                    readKeyFrames(bone, "scale", channel.scale);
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
            JsonElement value = entry.getValue();
            if (value.isJsonPrimitive()) {
                // Blockbench 对 scale 常常直接写一个数，三个轴同值。
                float uniform = value.getAsFloat();
                output.add(new KeyFrame(Float.parseFloat(entry.getKey()),
                        new float[] {uniform, uniform, uniform}));
                continue;
            }
            if (!value.isJsonArray()) {
                continue;
            }
            JsonArray array = value.getAsJsonArray();
            float[] triple = new float[] {
                    array.size() > 0 ? array.get(0).getAsFloat() : 0.0F,
                    array.size() > 1 ? array.get(1).getAsFloat() : 0.0F,
                    array.size() > 2 ? array.get(2).getAsFloat() : 0.0F
            };
            output.add(new KeyFrame(Float.parseFloat(entry.getKey()), triple));
        }
        output.sort((a, b) -> Float.compare(a.time, b.time));
    }

    protected static final class KeyFrame {
        final float time;
        final float[] value;

        KeyFrame(float time, float[] value) {
            this.time = time;
            this.value = value;
        }
    }

    protected static final class Channel {
        final List<KeyFrame> rotation = new ArrayList<>();
        final List<KeyFrame> position = new ArrayList<>();
        final List<KeyFrame> scale = new ArrayList<>();
    }

    protected static final class Clip {
        public float length;
        public boolean loop;
        final Map<String, Channel> bones = new HashMap<>();
    }
}
