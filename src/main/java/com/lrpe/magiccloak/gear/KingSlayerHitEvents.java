package com.lrpe.magiccloak.gear;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.proto.ProtoItems;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import org.joml.Vector3f;

/**
 * 诛王剑的打击反馈：命中瞬间在目标身上炸开一圈血色冲击环，配一记低沉的闷响。
 *
 * <p>只在伤害真正结算后触发（{@link LivingDamageEvent.Post}），被护甲完全挡下的那一击
 * 不会给特效，避免「空砍也震」的廉价感。
 */
@EventBusSubscriber(modid = MagicCloak.MODID)
public final class KingSlayerHitEvents {
    private static final DustParticleOptions BLOOD_DUST =
            new DustParticleOptions(new Vector3f(0.78F, 0.06F, 0.12F), 1.5F);

    private KingSlayerHitEvents() {
    }

    @SubscribeEvent
    public static void onDamagePost(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        ItemStack weapon = player.getMainHandItem();
        if (!weapon.is(ProtoItems.KING_SLAYER_SWORD.get())) {
            return;
        }
        if (!(event.getEntity().level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 center = event.getEntity().position();

        // 血色冲击环：12 点绕目标一圈向外斜上散开
        for (int i = 0; i < 12; i++) {
            double angle = Math.PI * 2 * i / 12;
            double dx = Math.cos(angle) * 0.55;
            double dz = Math.sin(angle) * 0.55;
            level.sendParticles(BLOOD_DUST, center.x, center.y + 0.95, center.z, 0, dx, 0.35, dz, 0.18);
        }
        // 中心补一圈暴击星火
        level.sendParticles(ParticleTypes.CRIT, center.x, center.y + 1.0, center.z, 8, 0.3, 0.3, 0.3, 0.4);
        // 低沉的金属/兽吼混合闷响
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.WITHER_HURT, SoundSource.PLAYERS, 0.85F, 0.45F);
    }
}
