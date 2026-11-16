package com.lrpe.magiccloak.client;

import com.lrpe.magiccloak.MagicCloak;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

/**
 * 披风穿戴纹理的选择规则。
 *
 * <p>48 个变体（12 效果 × 4 等级）各对应一张实体披风纹理，
 * 路径为 {@code textures/entity/magic_cloak_<effect>_<level>.png}。
 * 效果顺序与纹理生成脚本、BuffDefinitions 完全一致。
 */
public final class CloakWearTextures {
    /** 效果注册名路径，顺序 = gen-textures EFFECTS = BuffDefinitions.ALLOWED_BUFFS。 */
    private static final String[] EFFECT_PATHS = {
            "speed", "strength", "resistance", "fire_resistance",
            "night_vision", "regeneration", "jump_boost", "water_breathing",
            "invisibility", "luck", "saturation", "haste",
    };

    private CloakWearTextures() {
    }

    /**
     * 读取披风物品的 custom_model_data 并返回对应穿戴纹理；无效索引返回 null。
     */
    public static ResourceLocation forCloak(ItemStack stack) {
        CustomModelData data = stack.get(DataComponents.CUSTOM_MODEL_DATA);
        if (data == null) {
            return null;
        }
        return forIndex(data.value());
    }

    /**
     * 按模型索引（1..48）返回穿戴纹理 ResourceLocation。
     */
    public static ResourceLocation forIndex(int index) {
        if (index < 1 || index > 48) {
            return null;
        }
        int zero = index - 1;
        int ordinal = zero / 4;
        int level = zero % 4 + 1;
        String path = "textures/entity/magic_cloak_" + EFFECT_PATHS[ordinal] + "_" + level + ".png";
        return ResourceLocation.fromNamespaceAndPath(MagicCloak.MODID, path);
    }
}
