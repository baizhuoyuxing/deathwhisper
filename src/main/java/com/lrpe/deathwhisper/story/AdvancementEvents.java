package com.lrpe.deathwhisper.story;

import com.lrpe.deathwhisper.Deathwhisper;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.warden.Warden;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/**
 * 隐藏成就「无人认罪」的判定入口。
 *
 * <p>这个成就原先写在 advancement JSON 的 {@code entity_hurt_player} 条件里，只声明了
 * 「伤害实体是监守者」，实际跑起来任何亡灵生物碰到玩家都能命中判据，白送成就。
 * 现在 JSON 只剩一个 {@code minecraft:impossible} 占位判据，是否达成完全由这里决定：
 * 只有伤害的施加者确实是监守者（{@link Warden}）时才发放。
 */
@EventBusSubscriber(modid = Deathwhisper.MODID)
public class AdvancementEvents {

    /** {@code data/deathwhisper/advancement/warden_verdict.json}。 */
    private static final ResourceLocation WARDEN_VERDICT =
            ResourceLocation.fromNamespaceAndPath(Deathwhisper.MODID, "warden_verdict");

    /** 与 JSON 里的判据名保持一致。 */
    private static final String CRITERION = "warden_hit";

    @SubscribeEvent
    public static void onIncomingDamage(LivingIncomingDamageEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }
        // 创造/旁观是「没被打到」，不该算达成
        if (player.isCreative() || player.isSpectator()) {
            return;
        }
        var source = event.getSource();
        boolean fromWarden = source.getEntity() instanceof Warden
                || source.getDirectEntity() instanceof Warden;
        if (!fromWarden) {
            return;
        }
        AdvancementHolder holder = player.server.getAdvancements().get(WARDEN_VERDICT);
        if (holder != null) {
            player.getAdvancements().award(holder, CRITERION);
        }
    }
}
