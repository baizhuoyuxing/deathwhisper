package com.lrpe.deathwhisper.realm;

import com.lrpe.deathwhisper.Deathwhisper;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.Level;

/**
 * 自定义维度的 ResourceKey 汇总。
 *
 * <p>原先这些常量挂在测试用物品 {@code DimensionTesterProto} 上，测试器删除后
 * 单独抽出，避免业务代码为了一个维度 key 依赖一个已废弃的物品类。
 */
public final class RealmDimensions {
    /** 亡灵领域「死寂荒原」，路径与 {@code data/deathwhisper/dimension/undead_realm.json} 一致。 */
    public static final ResourceKey<Level> UNDEAD_REALM = ResourceKey.create(
            Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(Deathwhisper.MODID, "undead_realm"));

    private RealmDimensions() {
    }
}
