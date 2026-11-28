package com.lrpe.deathwhisper.gear;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.proto.ProtoItems;
import com.lrpe.deathwhisper.undead.Necromancer;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import org.joml.Vector3f;

/**
 * 诛王剑的战斗机制：
 * <ul>
 *   <li><b>亡灵特攻</b>：对亡灵阵营额外 +4 点伤害；</li>
 *   <li><b>残血处决</b>：目标血量低于 18% 最大生命时，这一剑直接补足致命伤害；</li>
 *   <li><b>命中吸血</b>：按实际造成伤害的 18% 治疗持有者；</li>
 *   <li><b>击杀成长</b>：用诛王剑击杀后叠加「弑王」层数，每层 +3% 伤害，
 *       最多 10 层；8 秒内没有新击杀则清空。</li>
 * </ul>
 *
 * <p>命中后的血色冲击环与闷响保留在 {@link LivingDamageEvent.Post}。
 * 对亡灵法师的「封印复活」不在此处：致命判定在
 * {@link Necromancer#hurt} 中识别诛王剑来源，魂匣在场也不会触发借魂。
 */
@EventBusSubscriber(modid = Deathwhisper.MODID)
public final class KingSlayerHitEvents {
    private static final DustParticleOptions BLOOD_DUST =
            new DustParticleOptions(new Vector3f(0.78F, 0.06F, 0.12F), 1.5F);

    /** 亡灵阵营额外伤害。 */
    private static final float UNDEAD_BONUS = 4.0F;
    /** 处决血线（占最大生命比例）。 */
    private static final float EXECUTE_FRACTION = 0.18F;
    /** 吸血比例。 */
    private static final float LIFESTEAL_RATIO = 0.18F;
    /** 每层击杀成长的伤害增幅。 */
    private static final float STACK_DAMAGE = 0.03F;
    /** 成长层数上限。 */
    private static final int MAX_STACKS = 10;
    /** 击杀刷新窗口（tick）：8 秒。 */
    private static final long STACK_WINDOW_TICKS = 160L;

    /** 玩家 UUID → 当前层数。 */
    private static final Map<UUID, Integer> KILL_STACKS = new HashMap<>();
    /** 玩家 UUID → 最近一次击杀的游戏时间（tick）。 */
    private static final Map<UUID, Long> LAST_KILL_TIME = new HashMap<>();

    private KingSlayerHitEvents() {
    }

    /** 伤害结算前：特攻、处决、成长层数都在这里改最终伤害。 */
    @SubscribeEvent
    public static void onDamagePre(LivingDamageEvent.Pre event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof Player player)) {
            return;
        }
        if (!isKingBlade(player.getMainHandItem())) {
            return;
        }

        LivingEntity target = event.getEntity();
        float amount = event.getContainer().getNewDamage();

        int stacks = currentStacks(player);
        if (stacks > 0) {
            amount *= 1.0F + STACK_DAMAGE * stacks;
        }

        if (Necromancer.isUndeadFaction(target)) {
            amount += UNDEAD_BONUS;
        }

        // 残血处决：直接把伤害抬到「当前血量 + 1」，保证这一击致命
        if (target.getHealth() > 0.0F
                && target.getHealth() <= target.getMaxHealth() * EXECUTE_FRACTION) {
            amount = Math.max(amount, target.getHealth() + 1.0F);
        }

        event.getContainer().setNewDamage(amount);
    }

    /** 伤害结算后：吸血 + 血色冲击反馈。 */
    @SubscribeEvent
    public static void onDamagePost(LivingDamageEvent.Post event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!isKingBlade(player.getMainHandItem())) {
            return;
        }

        float dealt = event.getNewDamage();
        if (dealt > 0.0F) {
            player.heal(dealt * LIFESTEAL_RATIO);
        }

        if (!(event.getEntity().level() instanceof ServerLevel level)) {
            return;
        }
        LivingEntity target = event.getEntity();
        var center = target.position();

        // 血色冲击环：12 点绕目标一圈向外斜上散开
        for (int i = 0; i < 12; i++) {
            double angle = Math.PI * 2 * i / 12;
            double dx = Math.cos(angle) * 0.55;
            double dz = Math.sin(angle) * 0.55;
            level.sendParticles(BLOOD_DUST, center.x, center.y + 0.95, center.z, 0, dx, 0.35, dz, 0.18);
        }
        level.sendParticles(ParticleTypes.CRIT, center.x, center.y + 1.0, center.z, 8, 0.3, 0.3, 0.3, 0.4);
        level.playSound(null, center.x, center.y, center.z,
                SoundEvents.WITHER_HURT, SoundSource.PLAYERS, 0.85F, 0.45F);
    }

    /** 用诛王剑击杀：叠加成长层数并刷新窗口。 */
    @SubscribeEvent
    public static void onKill(LivingDeathEvent event) {
        DamageSource source = event.getSource();
        if (!(source.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        if (!isKingBlade(player.getMainHandItem())) {
            return;
        }
        long now = player.level().getGameTime();
        int current = currentStacks(player); // 过期会先清零
        int next = Math.min(MAX_STACKS, current + 1);
        KILL_STACKS.put(player.getUUID(), next);
        LAST_KILL_TIME.put(player.getUUID(), now);
    }

    /** 读取玩家当前有效层数；超过窗口未击杀则清零。 */
    private static int currentStacks(Player player) {
        UUID id = player.getUUID();
        Long last = LAST_KILL_TIME.get(id);
        if (last == null || player.level().getGameTime() - last > STACK_WINDOW_TICKS) {
            KILL_STACKS.put(id, 0);
            return 0;
        }
        return KILL_STACKS.getOrDefault(id, 0);
    }

    private static boolean isKingBlade(ItemStack stack) {
        return stack.is(ProtoItems.KING_SLAYER_SWORD.get());
    }
}
