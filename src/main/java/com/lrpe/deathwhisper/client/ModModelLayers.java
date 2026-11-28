package com.lrpe.deathwhisper.client;

import com.lrpe.deathwhisper.Deathwhisper;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.resources.ResourceLocation;

/**
 * 自定义实体模型层位置：每个实体对应一个 {@link ModelLayerLocation}，
 * 在模型层注册事件中绑定其 LayerDefinition，并在渲染器中 bakeLayer 使用。
 */
public class ModModelLayers {

    public static final ModelLayerLocation UNDEAD_PUPPET =
            register("undead_puppet");

    public static final ModelLayerLocation WRAITH_ARCHER =
            register("wraith_archer");

    public static final ModelLayerLocation BLACKGUARD_TITAN =
            register("blackguard_titan");

    public static final ModelLayerLocation NECROMANCER =
            register("necromancer");

    public static final ModelLayerLocation SKELETAL_PTEROSAUR =
            register("skeletal_pterosaur");

    public static final ModelLayerLocation SOUL_SHARD =
            register("soul_shard");

    private static ModelLayerLocation register(String name) {
        return new ModelLayerLocation(
                ResourceLocation.fromNamespaceAndPath(Deathwhisper.MODID, name), "main");
    }
}
