package com.lrpe.deathwhisper.invasion;

import com.lrpe.deathwhisper.Deathwhisper;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import com.lrpe.deathwhisper.undead.SkeletalPterosaur;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.minecraft.world.entity.Entity;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * 系统 B 取魂行为：亡灵傀儡击杀任意生物时，灵魂从受害者处逸出，傀儡随即进入引导状态——
 * 在其正前方召唤衍生传送门并原地站立 10 秒。
 *
 * <p>灵魂进度不再在击杀瞬间增加，而是等引导顺利结束后由傀儡自身推进。玩家在这 10 秒内
 * 击杀傀儡，其衍生传送门会随之消失、本次取魂被阻止，这是唯一的干预手段。
 */
@EventBusSubscriber(modid = Deathwhisper.MODID)
public class SoulHarvestEvents {

    @SubscribeEvent
    public static void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof LivingEntity victim) || victim.level().isClientSide()) {
            return;
        }
        // 击杀者是亡灵傀儡或骸骨翼龙，且受害者不是这两者本身
        Entity killer = event.getSource().getEntity();
        if (victim instanceof UndeadPuppet || victim instanceof SkeletalPterosaur) {
            return;
        }
        if (!(killer instanceof UndeadPuppet) && !(killer instanceof SkeletalPterosaur)) {
            return;
        }
        if (!(victim.level() instanceof ServerLevel level)) {
            return;
        }

        SoulInvasionState state = SoulInvasionState.get(level);
        if (!state.isCollecting()) {
            return;
        }

        // 灵魂从受害者身体处逸出
        level.sendParticles(
                ParticleTypes.SCULK_SOUL,
                victim.getX(), victim.getY() + victim.getBbHeight() * 0.5, victim.getZ(),
                12, 0.3, 0.4, 0.3, 0.02);

        // 开始引导：正前方召唤衍生传送门、原地静止 10 秒。
        // 摄魂值按受害者体积算：普通 1，大型生物 10。
        int soulValue = SoulValues.forVictim(victim);
        if (killer instanceof UndeadPuppet puppet) {
            puppet.beginChanneling(soulValue);
        } else if (killer instanceof SkeletalPterosaur pterosaur) {
            pterosaur.beginChanneling(soulValue);
        }
    }
}
