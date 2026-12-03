package com.lrpe.deathwhisper.client.renderer;

import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;

/**
 * 2 倍密度版盾牌模型：几何尺寸翻倍、UV 也翻倍，渲染时再缩回一半，
 * 外观尺寸与原版盾牌一致，但盾面可有 24x44 个像素而不是 12x22。
 */
public class BulwarkShieldModel extends Model {

    private final ModelPart root;
    private final ModelPart plate;
    private final ModelPart handle;

    public BulwarkShieldModel(ModelPart root) {
        super(RenderType::entitySolid);
        this.root = root;
        this.plate = root.getChild("plate");
        this.handle = root.getChild("handle");
    }

    public static LayerDefinition createLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition part = mesh.getRoot();
        part.addOrReplaceChild("plate",
                CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-12.0F, -22.0F, -4.0F, 24.0F, 44.0F, 2.0F),
                PartPose.ZERO);
        part.addOrReplaceChild("handle",
                CubeListBuilder.create().texOffs(52, 0)
                        .addBox(-2.0F, -6.0F, -2.0F, 4.0F, 12.0F, 12.0F),
                PartPose.ZERO);
        return LayerDefinition.create(mesh, 128, 128);
    }

    public ModelPart plate() {
        return this.plate;
    }

    public ModelPart handle() {
        return this.handle;
    }

    @Override
    public void renderToBuffer(com.mojang.blaze3d.vertex.PoseStack poseStack, com.mojang.blaze3d.vertex.VertexConsumer buffer,
                               int packedLight, int packedOverlay, int color) {
        this.root.render(poseStack, buffer, packedLight, packedOverlay, color);
    }
}
