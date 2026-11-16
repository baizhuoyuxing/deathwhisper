package com.lrpe.magiccloak.proto;

import com.lrpe.magiccloak.MagicCloak;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * 阶段 0 风险4 核心：在伤害结算前拦截对免疫 Boss 的攻击。
 *
 * <p>监听 {@link LivingIncomingDamageEvent}（可取消，位于无敌检查之后、伤害减免之前）：
 * 若受击者是 {@link ImmuneBossProto}，且伤害来源的武器不是 {@link SlayerSwordProto}，
 * 直接取消事件，使 Boss 对一切非诛王剑的伤害免疫；诛王剑则正常放行。
 */
@EventBusSubscriber(modid = MagicCloak.MODID)
public class ProtoDamageEvents {
    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ImmuneBossProto)) {
            return;
        }

        ItemStack weapon = event.getSource().getWeaponItem();
        boolean isSlayerSword = weapon != null && weapon.getItem() instanceof SlayerSwordProto;
        if (!isSlayerSword) {
            event.setCanceled(true);
        }
    }
}
