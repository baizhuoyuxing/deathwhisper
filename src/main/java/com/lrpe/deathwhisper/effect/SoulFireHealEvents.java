package com.lrpe.deathwhisper.effect;

import com.lrpe.deathwhisper.Deathwhisper;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingHealEvent;

/**
 * 魂火状态下生命恢复减半。
 *
 * <p>NeoForge 把 {@code LivingEntity.heal()} 接进了 {@code LivingHealEvent}，
 * 所以自然回血、再生（Regeneration）药水、治疗药水、金苹果之类只要最终走 heal，
 * 都会先经过这里被乘 0.5。
 */
@EventBusSubscriber(modid = Deathwhisper.MODID)
public class SoulFireHealEvents {

    private static final float SOUL_FIRE_HEAL_SCALE = 0.5F;

    @SubscribeEvent
    public static void onLivingHeal(LivingHealEvent event) {
        if (event.getEntity().hasEffect(ProtoEffects.SOUL_FIRE)) {
            event.setAmount(event.getAmount() * SOUL_FIRE_HEAL_SCALE);
        }
    }
}
