package com.lrpe.deathwhisper.effect;

import com.lrpe.deathwhisper.Deathwhisper;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** 模组状态效果注册表。 */
public class ProtoEffects {

    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, Deathwhisper.MODID);

    /** 魂火：游魂箭命中附加，移速 -30% 且生命恢复减半。 */
    public static final DeferredHolder<MobEffect, MobEffect> SOUL_FIRE =
            EFFECTS.register("soul_fire", SoulFireEffect::new);
}
