package com.lrpe.deathwhisper.gear;

import com.lrpe.deathwhisper.Deathwhisper;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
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
@EventBusSubscriber(modid = Deathwhisper.MODID)
public class BulwarkBlockEvents {

    private static final double BLOCK_DOT = -0.15D;
    private static final float COUNTER_DAMAGE = 4.0F;

    /** 普通格挡反施的凋零诅咒（I，1.5 秒）。 */
    private static final int CURSE_TICKS = 30;
    /** 完美格挡范围诅咒：凋零 II、缓速 II，3 秒。 */
    private static final int PERFECT_DEBUFF_TICKS = 60;
    /** 完美格挡吸血量（2 点 = 1 颗心）。 */
    private static final float PERFECT_LIFESTEAL = 2.0F;
    /** 完美格挡给予的伤害吸收（8 点 = 4 颗黄心，10 秒）。 */
    private static final int ABSORPTION_AMPLIFIER = 1;
    private static final int ABSORPTION_TICKS = 200;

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
            // 普通格挡也会顺着兵刃反咬一口：给攻击者短暂凋零。
            if (source.getEntity() instanceof LivingEntity attacker && attacker.isAlive()) {
                applyCurse(attacker, CURSE_TICKS, 0);
            }
            player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.SHIELD_BLOCK, player.getSoundSource(), 0.8F, 0.9F);
        }
    }

    /** 给目标挂凋零诅咒；已有更强/更久效果时由原版效果合并规则处理。 */
    private static void applyCurse(LivingEntity target, int ticks, int amplifier) {
        target.addEffect(new MobEffectInstance(
                MobEffects.WITHER, ticks, amplifier, false, true, true));
        if (target.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SMOKE,
                    target.getX(), target.getY() + target.getBbHeight() * 0.6D, target.getZ(),
                    10, 0.3D, 0.5D, 0.3D, 0.01D);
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
            // 完美反击附带亡灵诅咒：凋零 II + 缓速 II。
            target.addEffect(new MobEffectInstance(
                    MobEffects.WITHER, PERFECT_DEBUFF_TICKS, 1, false, true, true));
            target.addEffect(new MobEffectInstance(
                    MobEffects.MOVEMENT_SLOWDOWN, PERFECT_DEBUFF_TICKS, 1, false, true, true));
        }

        // 魂火反哺：少量吸血，并凝出一层伤害吸收魂盾。
        player.heal(PERFECT_LIFESTEAL);
        player.addEffect(new MobEffectInstance(
                MobEffects.ABSORPTION, ABSORPTION_TICKS, ABSORPTION_AMPLIFIER,
                false, true, true));

        if (player.level() instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                    player.getX(), player.getY() + 1.0D, player.getZ(),
                    24, 1.2D, 0.8D, 1.2D, 0.04D);
            server.sendParticles(ParticleTypes.SWEEP_ATTACK,
                    player.getX(), player.getY() + 0.6D, player.getZ(),
                    10, 1.0D, 0.4D, 1.0D, 0.02D);
            server.sendParticles(ParticleTypes.HEART,
                    player.getX(), player.getY() + 1.4D, player.getZ(),
                    6, 0.5D, 0.4D, 0.5D, 0.0D);
        }
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.SHIELD_BLOCK, player.getSoundSource(), 1.0F, 0.65F);
    }
}
