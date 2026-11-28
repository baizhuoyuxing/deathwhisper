package com.lrpe.deathwhisper.effect;

import com.lrpe.deathwhisper.Deathwhisper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

/**
 * 「魂火」：游魂箭命中后附加的负面状态。
 *
 * <p>两个效果：
 * <ol>
 *   <li>移速 -30%（{@link AttributeModifier.Operation#ADD_MULTIPLIED_TOTAL} 下 -0.30 即乘以 0.7）；</li>
 *   <li>生命恢复减半 —— 由 {@link SoulFireHealEvents} 监听 {@code LivingHealEvent} 实现，
 *       所以自然回血、再生药水、治疗效果全都会被砍半。</li>
 * </ol>
 */
public class SoulFireEffect extends MobEffect {

    /** 状态图标底色：青蓝，与三只亡灵怪的眼光同族。 */
    public static final int COLOR = 0x3FE6FF;

    /** 默认持续时间（tick）：10 秒。 */
    public static final int DEFAULT_DURATION = 200;

    public SoulFireEffect() {
        super(MobEffectCategory.HARMFUL, COLOR);
        this.addAttributeModifier(
                Attributes.MOVEMENT_SPEED,
                ResourceLocation.fromNamespaceAndPath(Deathwhisper.MODID, "soul_fire_slowness"),
                -0.30D,
                AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
}
