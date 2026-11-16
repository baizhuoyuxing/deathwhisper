package com.lrpe.magiccloak.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.effect.MobEffect;

/**
 * 魔石与魔法披风共用的增益数据：增益类型 + 能量等级。
 *
 * @param effect 原版正面药水效果（Holder 形式，便于序列化与网络同步）
 * @param level  能量等级，范围 1~4，对应药水效果的强化程度
 */
public record CloakBuff(Holder<MobEffect> effect, int level) {
    public static final int MIN_LEVEL = 1;
    public static final int MAX_LEVEL = 4;

    public static final Codec<CloakBuff> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.MOB_EFFECT.holderByNameCodec()
                    .fieldOf("effect").forGetter(CloakBuff::effect),
            Codec.intRange(MIN_LEVEL, MAX_LEVEL)
                    .fieldOf("level").forGetter(CloakBuff::level)
    ).apply(instance, CloakBuff::new));

    public CloakBuff {
        if (level < MIN_LEVEL || level > MAX_LEVEL) {
            throw new IllegalArgumentException("增益等级必须在 " + MIN_LEVEL + "~" + MAX_LEVEL + " 之间: " + level);
        }
    }
}
