package com.lrpe.deathwhisper.client.model;

import com.lrpe.deathwhisper.undead.SoulShard;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * 灵魂碎片的小型模型：一个持续自转的立方体能量碎片。
 */
public class SoulShardModel extends HierarchicalModel<SoulShard> {

    private final ModelPart root;
    private final ModelPart shard;

    public SoulShardModel(ModelPart root) {
        this.root = root;
        this.shard = root.getChild("shard");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("shard",
                CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-2.0F, -2.0F, -2.0F, 4.0F, 4.0F, 4.0F),
                PartPose.offset(0.0F, 2.0F, 0.0F));
        return LayerDefinition.create(mesh, 16, 16);
    }

    @Override
    public ModelPart root() {
        return this.root;
    }

    @Override
    public void setupAnim(SoulShard entity, float limbSwing, float limbSwingAmount,
                          float ageInTicks, float netHeadYaw, float headPitch) {
        this.shard.yRot = ageInTicks * 0.15F;
        this.shard.xRot = ageInTicks * 0.1F;
    }
}
