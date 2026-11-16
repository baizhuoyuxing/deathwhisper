package com.lrpe.magiccloak.event;

import com.lrpe.magiccloak.component.CloakBuff;
import com.lrpe.magiccloak.integration.CuriosIntegration;
import com.lrpe.magiccloak.item.CloakModels;
import com.lrpe.magiccloak.recipe.BuffDefinitions;
import com.lrpe.magiccloak.registry.ModDataComponents;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.tick.EntityTickEvent;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/**
 * 披风 / 魔石的动态粒子（仅服务端生成，自动同步给附近玩家）。
 *
 * <ul>
 *   <li>穿戴披风（胸甲槽或 Curios 背槽）：效果色粒子绕身螺旋上升，形成光环；</li>
 *   <li>手持披风 / 魔石：在手部附近持续飘散效果色能量粒子。</li>
 * </ul>
 * 能量等级越高，粒子越密、间隔越短。定制效果用硬编码色，模组效果用效果自身颜色。
 */
public final class CloakParticleHandler {
    private CloakParticleHandler() {
    }

    public static void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (entity.level().isClientSide
                || !(entity instanceof LivingEntity living)
                || !(entity.level() instanceof ServerLevel level)) {
            return;
        }

        spawnWornAura(level, living);
        spawnHeldParticles(level, living, living.getMainHandItem(), 0);
        spawnHeldParticles(level, living, living.getOffhandItem(), 1);
    }

    /**
     * 穿戴披风的螺旋光环。
     */
    private static void spawnWornAura(ServerLevel level, LivingEntity living) {
        List<CloakBuff> worn = collectWornBuffs(living);
        int tick = living.tickCount;
        for (int i = 0; i < worn.size(); i++) {
            CloakBuff buff = worn.get(i);
            int interval = Math.max(1, 5 - buff.level());
            if (tick % interval != 0) {
                continue;
            }
            DustParticleOptions options = dust(buff);
            double angle = Math.toRadians(tick * 12.0 + i * 120.0);
            double heightPhase = ((tick + i * 8) % 30) / 30.0;
            double py = living.getY() + 0.15 + heightPhase * 1.7;
            double radius = 0.45;
            double px = living.getX() + Math.cos(angle) * radius;
            double pz = living.getZ() + Math.sin(angle) * radius;
            level.sendParticles(options, px, py, pz, 1, 0.0, 0.0, 0.0, 0.0);
        }
    }

    /**
     * 手持物品的能量飘散。phase 用于主副手错开。
     */
    private static void spawnHeldParticles(ServerLevel level, LivingEntity living,
                                           ItemStack hand, int phase) {
        if (hand == null || hand.isEmpty()) {
            return;
        }
        CloakBuff buff = hand.get(ModDataComponents.CLOAK_BUFF.get());
        if (buff == null) {
            return;
        }
        int interval = Math.max(1, 4 - buff.level());
        if ((living.tickCount + phase) % interval != 0) {
            return;
        }
        DustParticleOptions options = dust(buff);
        double side = phase == 0 ? 0.35 : -0.35;
        double px = living.getX() + side + (living.getRandom().nextDouble() - 0.5) * 0.18;
        double py = living.getY() + 0.85 + living.getRandom().nextDouble() * 0.45;
        double pz = living.getZ() + (living.getRandom().nextDouble() - 0.5) * 0.18;
        level.sendParticles(options, px, py, pz, 1, 0.01, 0.02, 0.01, 0.01);
    }

    /**
     * 收集胸甲槽与 Curios 背槽中全部披风的增益（Curios 可选）。
     */
    private static List<CloakBuff> collectWornBuffs(LivingEntity living) {
        List<CloakBuff> result = new ArrayList<>();
        addBuff(result, living.getItemBySlot(EquipmentSlot.CHEST));
        if (ModList.get().isLoaded("curios")) {
            CuriosIntegration.forEachBackStack(living, stack -> addBuff(result, stack));
        }
        return result;
    }

    private static void addBuff(List<CloakBuff> target, ItemStack stack) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        CloakBuff buff = stack.get(ModDataComponents.CLOAK_BUFF.get());
        if (buff != null) {
            target.add(buff);
        }
    }

    /**
     * 按增益与等级构建效果色 dust 粒子：定制效果用硬编码色，模组效果用效果自身色。
     */
    private static DustParticleOptions dust(CloakBuff buff) {
        int rgb = BuffDefinitions.isAllowed(buff.effect())
                ? CloakModels.getColor(buff.effect(), buff.level())
                : CloakModels.getDynamicColor(buff.effect(), buff.level());
        Vector3f color = Vec3.fromRGB24(rgb).toVector3f();
        // 粒子刻意做小、精致，避免大块遮挡
        float scale = 0.35f + buff.level() * 0.05f;
        return new DustParticleOptions(color, scale);
    }
}
