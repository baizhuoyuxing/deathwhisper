package com.lrpe.magiccloak.gear;

import com.lrpe.magiccloak.MagicCloak;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.List;

/**
 * 殓骸黑盾格挡判定：
 * 普通举盾抵消正面可格挡伤害；举盾前 10 tick 为完美窗口，触发范围魂火反击。
 */
@EventBusSubscriber(modid = MagicCloak.MODID)
public class BulwarkBlockEvents {

    private static final double BLOCK_DOT = -0.15D;
    private static final float COUNTER_DAMAGE = 4.0F;

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!player.isUsingItem()) {
            return;
        }

        ItemStack stack = player.getUseItem();
        if (!(stack.getItem() instanceof BlackguardBulwarkItem shield)) {
            return;
        }

        DamageSource source = event.getSource();
        if (source.is(DamageTypeTags.BYPASSES_SHIELD) || source.getEntity() == null) {
            return;
        }
        if (!isInFront(player, source)) {
            return;
        }

        int duration = shield.getUseDuration(stack, player);
        int elapsed = duration - player.getUseItemRemainingTicks();
        boolean perfect = elapsed >= 0
                && elapsed <= BlackguardBulwarkItem.PERFECT_WINDOW_TICKS
                && !player.getCooldowns().isOnCooldown(shield);

        event.setCanceled(true);
        stack.hurtAndBreak(perfect ? 2 : Math.max(1, (int) Math.ceil(event.getAmount() * 0.5F)),
                player, shield.getUsedSlot(player));

        if (perfect) {
            counterattack(player);
            player.getCooldowns().addCooldown(shield, BlackguardBulwarkItem.PERFECT_COOLDOWN_TICKS);
        } else {
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.SHIELD_BLOCK, player.getSoundSource(), 0.8F, 0.9F);
        }
    }

    private static boolean isInFront(Player player, DamageSource source) {
        Vec3 sourcePos = source.getSourcePosition();
        if (sourcePos == null) {
            return true;
        }
        Vec3 eye = player.getEyePosition();
        Vec3 toSource = sourcePos.subtract(eye);
        if (toSource.lengthSqr() < 1.0E-4D) {
            return true;
        }
        return player.getViewVector(1.0F).dot(toSource.normalize()) >= BLOCK_DOT;
    }

    private static void counterattack(ServerPlayer player) {
        AABB area = player.getBoundingBox().inflate(3.2D, 1.0D, 3.2D);
        List<LivingEntity> targets = player.level().getEntitiesOfClass(LivingEntity.class, area,
                target -> target != player && target.isAlive() && !player.isAlliedTo(target));

        for (LivingEntity target : targets) {
            if (target.hurt(player.damageSources().playerAttack(player), COUNTER_DAMAGE)) {
                target.knockback(0.75D, player.getX() - target.getX(), player.getZ() - target.getZ());
            }
        }

        if (player.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                    player.getX(), player.getY() + 1.0D, player.getZ(),
                    24, 1.2D, 0.8D, 1.2D, 0.04D);
            server.sendParticles(ParticleTypes.SWEEP_ATTACK,
                    player.getX(), player.getY() + 0.6D, player.getZ(),
                    10, 1.0D, 0.4D, 1.0D, 0.02D);
        }
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.SHIELD_BLOCK, player.getSoundSource(), 1.0F, 0.65F);
    }
}
