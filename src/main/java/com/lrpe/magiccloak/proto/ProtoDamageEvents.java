package com.lrpe.magiccloak.proto;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.gear.KingSlayerSword;
import com.lrpe.magiccloak.gear.QuadCondensationSword;
import com.lrpe.magiccloak.undead.Necromancer;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * Boss 不死之身的拦截逻辑：只作用于正式 Boss「亡灵法师」。
 *
 * <p>监听 {@link LivingIncomingDamageEvent}（可取消，位于无敌检查之后、伤害减免之前）：
 * 若受击者是 {@link Necromancer}，且伤害来源的武器不是正式版 {@link QuadCondensationSword}
 * 或 {@link KingSlayerSword}，直接取消事件；这两把剑正常放行。
 * 诛王剑的致命一击会在法师的复活判定中被识别为「封印」，直接进入真死亡。
 */
@EventBusSubscriber(modid = MagicCloak.MODID)
public class ProtoDamageEvents {
    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof Necromancer)) {
            return;
        }

        ItemStack weapon = event.getSource().getWeaponItem();
        boolean isBossSlayer = weapon != null
                && (weapon.getItem() instanceof QuadCondensationSword
                || weapon.getItem() instanceof KingSlayerSword);

        // 坚守者（Warden）的攻击与声波可正常伤害 Boss，作为环境级威胁
        boolean fromWarden = event.getSource().getEntity() instanceof Warden
                || event.getSource().getDirectEntity() instanceof Warden;

        if (!isBossSlayer && !fromWarden) {
            event.setCanceled(true);
        }
    }
}
