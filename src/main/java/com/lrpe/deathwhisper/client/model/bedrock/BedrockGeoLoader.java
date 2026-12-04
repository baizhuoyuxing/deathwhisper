package com.lrpe.deathwhisper.client.model.bedrock;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Bedrock（Blockbench 导出）几何 → Minecraft {@link LayerDefinition} 的运行时转换。
 *
 * <p>坐标换算（已用旧傀儡模型逐块对照验证）：
 * <ul>
 *   <li>Bedrock 的 y 向上、cube 的 origin 是最低角；Minecraft 的 y 向下、脚底在 y=24。</li>
 *   <li>bone 偏移：{@code (pivot - parentPivot)}，y 取反；根骨骼的虚拟父级放在
 *       {@code (0, height, 0)}，于是整只模型下沉 height，脚底落在 y=24。</li>
 *   <li>cube 局部坐标：{@code (origin - pivot)}，y 为 {@code pivotY - originY - sizeY}。</li>
 * </ul>
 *
 * <p>{@code height = 24 + 最低 cube 的 origin.y}，四个模型不管作者从哪里起脚，
 * 落到地上都对齐实体原点。
 */
public final class BedrockGeoLoader {

    /** 脚底在 Minecraft 模型坐标里的基准高度（与原版玩家腿底一致）。 */
    private static final float FOOT_Y = 24.0F;

    private static final Map<String, ModelData> CACHE = new ConcurrentHashMap<>();

    private BedrockGeoLoader() {
    }

    public static LayerDefinition load(String resource) {
        ModelData data = data(resource);
        MeshDefinition mesh = new MeshDefinition();
        addBone(mesh.getRoot(), new float[] {0.0F, data.height, 0.0F},
                data.bones.get(data.rootName), data);
        return LayerDefinition.create(mesh, data.texWidth, data.texHeight);
    }

    /**
     * 骨骼名 → 从烘焙根开始逐层 {@code getChild} 的路径。
     *
     * <p>ModelPart 的 children 是私有的，没法遍历，所以名字树在这里从 json 里取，
     * 模型基类拿路径去取 ModelPart。
     */
    public static Map<String, String[]> bonePaths(String resource) {
        return data(resource).paths;
    }

    private static ModelData data(String resource) {
        return CACHE.computeIfAbsent(resource, BedrockGeoLoader::parse);
    }

    private static ModelData parse(String resource) {
        try (InputStream input = BedrockGeoLoader.class.getResourceAsStream(resource)) {
            if (input == null) {
                throw new IllegalStateException("缺少 Bedrock 模型资源: " + resource);
            }
            JsonObject root = JsonParser.parseReader(
                    new InputStreamReader(input, StandardCharsets.UTF_8)).getAsJsonObject();
            JsonObject geometry = root.getAsJsonArray("minecraft:geometry").get(0).getAsJsonObject();
            JsonObject description = geometry.getAsJsonObject("description");

            ModelData data = new ModelData();
            data.texWidth = description.has("texture_width")
                    ? description.get("texture_width").getAsInt() : 64;
            data.texHeight = description.has("texture_height")
                    ? description.get("texture_height").getAsInt() : 32;

            float minOriginY = Float.MAX_VALUE;
            for (JsonElement element : geometry.getAsJsonArray("bones")) {
                JsonObject bone = element.getAsJsonObject();
                String name = bone.get("name").getAsString();
                data.bones.put(name, bone);
                data.children.put(name, new ArrayList<>());
                if (!bone.has("parent")) {
                    data.rootName = name;
                }
                if (bone.has("cubes")) {
                    for (JsonElement cubeElement : bone.getAsJsonArray("cubes")) {
                        float originY = cubeElement.getAsJsonObject()
                                .getAsJsonArray("origin").get(1).getAsFloat();
                        minOriginY = Math.min(minOriginY, originY);
                    }
                }
            }
            if (data.rootName == null) {
                throw new IllegalStateException("Bedrock 模型缺少无父骨骼的 root: " + resource);
            }
            for (JsonObject bone : data.bones.values()) {
                if (bone.has("parent")) {
                    data.children.get(bone.get("parent").getAsString())
                            .add(bone.get("name").getAsString());
                }
            }
            data.height = FOOT_Y + (minOriginY == Float.MAX_VALUE ? 0.0F : minOriginY);
            collectPaths(data, data.rootName, new ArrayList<>());
            return data;
        } catch (Exception exception) {
            throw new IllegalStateException("解析 Bedrock 模型失败: " + resource, exception);
        }
    }

    private static void collectPaths(ModelData data, String bone, List<String> parentPath) {
        List<String> path = new ArrayList<>(parentPath);
        path.add(bone);
        data.paths.put(bone, path.toArray(new String[0]));
        for (String child : data.children.get(bone)) {
            collectPaths(data, child, path);
        }
    }

    private static void addBone(PartDefinition parent, float[] parentPivot, JsonObject bone,
                                ModelData data) {
        String name = bone.get("name").getAsString();
        float[] pivot = readVec(bone, "pivot", 0.0F, 0.0F, 0.0F);

        CubeListBuilder cubes = CubeListBuilder.create();
        if (bone.has("cubes")) {
            for (JsonElement cubeElement : bone.getAsJsonArray("cubes")) {
                JsonObject cube = cubeElement.getAsJsonObject();
                float[] origin = readVec(cube, "origin", 0.0F, 0.0F, 0.0F);
                float[] size = readVec(cube, "size", 0.0F, 0.0F, 0.0F);
                JsonArray uv = cube.getAsJsonArray("uv");
                cubes.texOffs(uv.get(0).getAsInt(), uv.get(1).getAsInt());

                float x = origin[0] - pivot[0];
                float y = pivot[1] - origin[1] - size[1];
                float z = origin[2] - pivot[2];
                float inflate = cube.has("inflate") && cube.get("inflate").isJsonPrimitive()
                        ? cube.get("inflate").getAsFloat() : 0.0F;
                if (inflate != 0.0F) {
                    cubes.addBox(x, y, z, size[0], size[1], size[2], new CubeDeformation(inflate));
                } else {
                    cubes.addBox(x, y, z, size[0], size[1], size[2]);
                }
            }
        }

        float offsetX = pivot[0] - parentPivot[0];
        float offsetY = parentPivot[1] - pivot[1];
        float offsetZ = pivot[2] - parentPivot[2];
        PartPose pose;
        if (bone.has("rotation")) {
            float[] rotation = readVec(bone, "rotation", 0.0F, 0.0F, 0.0F);
            pose = PartPose.offsetAndRotation(offsetX, offsetY, offsetZ,
                    rotation[0] * Mth.DEG_TO_RAD,
                    rotation[1] * Mth.DEG_TO_RAD,
                    rotation[2] * Mth.DEG_TO_RAD);
        } else {
            pose = PartPose.offset(offsetX, offsetY, offsetZ);
        }

        PartDefinition definition = parent.addOrReplaceChild(name, cubes, pose);
        for (String childName : data.children.get(name)) {
            addBone(definition, pivot, data.bones.get(childName), data);
        }
    }

    private static float[] readVec(JsonObject object, String key, float dx, float dy, float dz) {
        if (!object.has(key)) {
            return new float[] {dx, dy, dz};
        }
        JsonArray array = object.getAsJsonArray(key);
        return new float[] {
                array.get(0).getAsFloat(),
                array.get(1).getAsFloat(),
                array.get(2).getAsFloat()
        };
    }

    private static final class ModelData {
        final Map<String, JsonObject> bones = new LinkedHashMap<>();
        final Map<String, List<String>> children = new LinkedHashMap<>();
        final Map<String, String[]> paths = new HashMap<>();
        String rootName;
        float height;
        int texWidth;
        int texHeight;
    }
}
