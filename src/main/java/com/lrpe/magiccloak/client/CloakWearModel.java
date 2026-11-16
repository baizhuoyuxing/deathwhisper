package com.lrpe.magiccloak.client;

import com.lrpe.magiccloak.MagicCloak;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;

/**
 * 穿戴在身上的魔法斗篷实体模型层。
 *
 * <p>只有一个部件 {@code cloak}：背后披风主体，宽 10、高 16、深 1 的薄片
 * （与原版披风同构），带物理摆动。采用 64×64 纹理，标准盒子 UV 展开。
 */
public final class CloakWearModel {
    /** 斗篷实体模型层位置。 */
    public static final ModelLayerLocation CLOAK_LAYER = new ModelLayerLocation(
            ResourceLocation.fromNamespaceAndPath(MagicCloak.MODID, "magic_cloak_wear"), "main");

    /** 纹理尺寸（宽、高）。 */
    public static final int TEXTURE_SIZE = 64;

    private CloakWearModel() {
    }

    /**
     * 构建斗篷 LayerDefinition：根节点下只挂 cloak 薄片。
     */
    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        // 背后披风主体：w=10,h=16,d=1，texOffs(0,0)
        root.addOrReplaceChild(
                "cloak",
                CubeListBuilder.create()
                        .texOffs(0, 0)
                        .addBox(-5.0F, 0.0F, -1.0F, 10.0F, 16.0F, 1.0F),
                PartPose.ZERO
        );
        return LayerDefinition.create(mesh, TEXTURE_SIZE, TEXTURE_SIZE);
    }

    /** 从已烘焙的根部件取出背后披风部件。 */
    public static ModelPart cloakPart(ModelPart root) {
        return root.getChild("cloak");
    }
}
