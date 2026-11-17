package com.lrpe.magiccloak.gear;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.network.ModNetworking;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

/**
 * 四凝之剑「风林火山」能力（山的击退抗性为物品属性，见 {@link QuadCondensationSword}）。
 *
 * <ul>
 *   <li>风：手持剑时，所有正面（有益）效果等级 +1。</li>
 *   <li>林：二段跳（客户端按键 + 网络包），落地后在此重置。</li>
 *   <li>火：手持剑攻击时，目标着火 4 秒。</li>
 * </ul>
 */
@EventBusSubscriber(modid = MagicCloak.MODID)
public class QuadSwordAbilityEvents {
    /** 火能力：目标着火秒数。 */
    public static final int FIRE_SECONDS = 4;

    /** 玩家 -> (效果注册名 -> 本剑已设置的 amplifier)，用于避免重复增强。 */
    private static final Map<UUID, Map<ResourceLocation, Integer>> BOOSTED = new HashMap<>();

    private static boolean holdingSword(Player player) {
        return player.getMainHandItem().getItem() instanceof QuadCondensationSword
                || player.getOffhandItem().getItem() instanceof QuadCondensationSword;
    }

    @SubscribeEvent
    public static void onPlayerTick(PlayerTickEvent.Post event) {
        Player player = event.getEntity();
        if (player.level().isClientSide()) {
            return;
        }

        // 林：落地重置二段跳
        if (player.onGround()) {
            ModNetworking.setUsedDoubleJump(player.getUUID(), false);
        }

        if (!holdingSword(player)) {
            // 不持剑：丢弃增强记录，增强效果自然过期，不做递归
            BOOSTED.remove(player.getUUID());
            return;
        }

        // 风：正面效果等级 +1
        Map<ResourceLocation, Integer> boosted = BOOSTED.computeIfAbsent(player.getUUID(), k -> new HashMap<>());
        List<MobEffectInstance> snapshot = new ArrayList<>(player.getActiveEffects());
        for (MobEffectInstance instance : snapshot) {
            if (!instance.getEffect().value().isBeneficial()) {
                continue;
            }
            ResourceLocation id = BuiltInRegistries.MOB_EFFECT.getKey(instance.getEffect().value());
            int current = instance.getAmplifier();
            Integer recorded = boosted.get(id);
            if (recorded != null && recorded == current) {
                continue;
            }
            // 外部施加/刷新的效果：提升一级
            player.removeEffect(instance.getEffect());
            MobEffectInstance upgraded = new MobEffectInstance(
                    instance.getEffect(),
                    instance.getDuration(),
                    current + 1,
                    instance.isAmbient(),
                    instance.isVisible());
            player.addEffect(upgraded);
            boosted.put(id, current + 1);
        }
        // 清理已不在身上的效果记录
        boosted.keySet().removeIf(id -> BuiltInRegistries.MOB_EFFECT.getHolder(id)
                .map(holder -> player.getEffect(holder) == null)
                .orElse(true));
    }

    @SubscribeEvent
    public static void onLivingDamage(LivingDamageEvent.Post event) {
        if (event.getSource().getEntity() instanceof Player player && holdingSword(player)) {
            event.getEntity().setRemainingFireTicks(FIRE_SECONDS * 20);
        }
    }
}
