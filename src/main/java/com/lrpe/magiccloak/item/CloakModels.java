package com.lrpe.magiccloak.item;

import com.lrpe.magiccloak.component.CloakBuff;
import com.lrpe.magiccloak.recipe.BuffDefinitions;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomModelData;

import java.util.Map;

/**
 * 披风 / 魔石的客户端外观映射规则（通用侧，服务端配方与粒子也可使用）。
 *
 * <p>1.21.1 没有 item_model 组件，独立彩色模型通过基础模型的 overrides 按
 * {@code custom_model_data} 切换。模型索引与纹理生成脚本保持一致：
 * {@code index = effectOrdinal * 4 + (level - 1) + 1}，取值 1~48。
 *
 * <p>同时集中 12 增益的基础色与等级混白规则，供动态粒子取色。
 */
public final class CloakModels {
    /** 各等级（索引 0~3 = L1~L4）混入白色的比例。 */
    private static final float[] WHITE_FRACTION = {0.0f, 0.15f, 0.30f, 0.45f};

    /** 增益注册名 -> 基础 RGB 颜色。 */
    private static final Map<ResourceLocation, Integer> BASE_COLORS = Map.ofEntries(
            Map.entry(ResourceLocation.withDefaultNamespace("speed"), 0x3CC6FF),
            Map.entry(ResourceLocation.withDefaultNamespace("strength"), 0xE02B20),
            Map.entry(ResourceLocation.withDefaultNamespace("resistance"), 0x8B8B92),
            Map.entry(ResourceLocation.withDefaultNamespace("fire_resistance"), 0xF07E1E),
            Map.entry(ResourceLocation.withDefaultNamespace("night_vision"), 0x2C2CC2),
            Map.entry(ResourceLocation.withDefaultNamespace("regeneration"), 0xEC5C9E),
            Map.entry(ResourceLocation.withDefaultNamespace("jump_boost"), 0x3FD24C),
            Map.entry(ResourceLocation.withDefaultNamespace("water_breathing"), 0x2E54D4),
            Map.entry(ResourceLocation.withDefaultNamespace("invisibility"), 0xA694CC),
            Map.entry(ResourceLocation.withDefaultNamespace("luck"), 0x58C92E),
            Map.entry(ResourceLocation.withDefaultNamespace("saturation"), 0xF0B01E),
            Map.entry(ResourceLocation.withDefaultNamespace("haste"), 0xC9A248)
    );

    private CloakModels() {
    }

    /**
     * 返回增益在白名单中的序号 0~11；非白名单增益返回 -1。
     */
    public static int ordinalOf(Holder<MobEffect> effect) {
        ResourceLocation key = BuiltInRegistries.MOB_EFFECT.getKey(effect.value());
        for (int i = 0; i < BuffDefinitions.ALLOWED_BUFFS.size(); i++) {
            ResourceLocation allowed = BuiltInRegistries.MOB_EFFECT
                    .getKey(BuffDefinitions.ALLOWED_BUFFS.get(i).value());
            if (allowed.equals(key)) {
                return i;
            }
        }
        return -1;
    }

    /**
     * 计算变体对应的 custom_model_data 值（1~48）。
     */
    public static int modelIndex(Holder<MobEffect> effect, int level) {
        return ordinalOf(effect) * 4 + (level - 1) + 1;
    }

    /**
     * 为物品堆写入与 cloack_buff 对应的 custom_model_data 组件，驱动彩色模型。
     */
    public static void applyModel(ItemStack stack, CloakBuff buff) {
        stack.set(DataComponents.CUSTOM_MODEL_DATA,
                new CustomModelData(modelIndex(buff.effect(), buff.level())));
    }

    /**
     * 计算增益与等级的最终颜色（等级越高越亮），供粒子使用。
     */
    public static int getColor(Holder<MobEffect> effect, int level) {
        ResourceLocation id = BuiltInRegistries.MOB_EFFECT.getKey(effect.value());
        int base = BASE_COLORS.getOrDefault(id, 0xFFFFFF);
        int index = Math.max(0, Math.min(WHITE_FRACTION.length - 1, level - 1));
        return mixWhite(base, WHITE_FRACTION[index]);
    }

    /**
     * 通用动态颜色：以效果自身的 {@link MobEffect#getColor()} 为基础色，再按等级混白。
     * 适用于任意模组增益（无需在 {@link #BASE_COLORS} 中登记）。
     */
    public static int getDynamicColor(Holder<MobEffect> effect, int level) {
        int base = effect.value().getColor();
        int index = Math.max(0, Math.min(WHITE_FRACTION.length - 1, level - 1));
        return mixWhite(base, WHITE_FRACTION[index]);
    }

    private static int mixWhite(int rgb, float fraction) {
        int r = (rgb >> 16) & 0xFF;
        int g = (rgb >> 8) & 0xFF;
        int b = rgb & 0xFF;
        r = lerp(r, fraction);
        g = lerp(g, fraction);
        b = lerp(b, fraction);
        return (r << 16) | (g << 8) | b;
    }

    private static int lerp(int channel, float fraction) {
        return Math.round(channel + (255 - channel) * fraction);
    }
}
