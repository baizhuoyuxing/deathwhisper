package com.lrpe.deathwhisper.undead;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.proto.ProtoEntities;
import com.lrpe.deathwhisper.proto.ProtoItems;
import com.lrpe.deathwhisper.proto.ProtoSounds;
import com.lrpe.deathwhisper.realm.RealmBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.BlockEvent;

import java.util.List;

/**
 * 魂匣的「重新召唤」用途：玩家把魂匣挖走后再次放下时，若附近已经没有存活的
 * 亡灵法师，就以魂匣为核心重新唤来一只，供通关后重复挑战。
 *
 * <p>注意区分两种放置：
 * <ul>
 *   <li>Boss 首次 tick 时由代码 {@code setBlock} 自动生成的魂匣<b>没有放置玩家</b>，
 *       本监听器只响应 {@link Player} 主动放置，因此不会在首战循环召唤；</li>
 *   <li>玩家手持魂匣方块放下才会触发。</li>
 * </ul>
 *
 * <p>召唤出的法师走 {@code create + addFreshEntity}，不经过 FinalizeSpawn，
 * 因此通关后的生成封锁（{@code MobSpawnSuppressor}）与维度生成限制不会拦它——
 * 这是玩家主动的召唤行为，与 {@code /summon} 同类。新法师首 tick 会通过
 * {@code SoulPhylacteryBlock.findVessel} 自动绑定到这个魂匣。
 */
@EventBusSubscriber(modid = Deathwhisper.MODID)
public final class PhylacterySummonEvents {

    /** 检查附近是否已有法师的半径（格）。 */
    private static final double BOSS_SEARCH_RADIUS = 128.0;
    /** 检查诛王剑是否已存在（玩家背包/掉落物）的半径。 */
    private static final double SWORD_SEARCH_RADIUS = 128.0;

    private PhylacterySummonEvents() {
    }

    @SubscribeEvent
    public static void onPhylacteryPlaced(BlockEvent.EntityPlaceEvent event) {
        if (!(event.getLevel() instanceof ServerLevel level)) {
            return;
        }
        if (!event.getPlacedBlock().is(RealmBlocks.SOUL_PHYLACTERY.get())) {
            return;
        }
        // 只响应玩家主动放置；代码自动生成的魂匣无玩家实体。
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }

        BlockPos pos = event.getPos();

        // 已有存活法师：不重复召唤。
        AABB bossArea = new AABB(pos).inflate(BOSS_SEARCH_RADIUS);
        boolean bossAlive = !level.getEntitiesOfClass(Necromancer.class, bossArea,
                Necromancer::isAlive).isEmpty();
        if (bossAlive) {
            player.displayClientMessage(
                    Component.translatable("deathwhisper.phylactery.boss_present"), true);
            return;
        }

        Necromancer boss = ProtoEntities.NECROMANCER.get().create(level);
        if (boss == null) {
            return;
        }

        BlockPos stand = findStandSpot(level, boss, pos);
        if (stand == null) {
            player.displayClientMessage(
                    Component.translatable("deathwhisper.phylactery.no_space"), true);
            boss.discard();
            return;
        }

        boss.moveTo(stand.getX() + 0.5, stand.getY(), stand.getZ() + 0.5,
                player.getYRot() + 180.0F, 0.0F);
        boss.setPersistenceRequired();

        // 诛王剑已在玩家手中或落在附近时，不再复制一把。
        if (kingSwordAlreadyAround(level, pos)) {
            boss.markSwordAlreadyDropped();
        }

        level.addFreshEntity(boss);

        // 召唤演出：魂火从匣顶炸开 + 召唤音效。
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 0.8;
        double z = pos.getZ() + 0.5;
        level.sendParticles(ParticleTypes.SOUL, x, y, z, 50, 0.7, 0.9, 0.7, 0.06);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 30, 0.5, 0.6, 0.5, 0.03);
        level.playSound(null, x, y, z, ProtoSounds.NECRO_SUMMON.get(),
                SoundSource.HOSTILE, 1.3F, 0.85F);

        player.displayClientMessage(
                Component.translatable("deathwhisper.phylactery.summoned"), false);
    }

    /**
     * 在魂匣外 2~4 格的环形位置找一个能容纳法师碰撞箱的落脚点。
     * 用地表高度图取 y，再用实体碰撞箱校验，避免刷进祭台/墙体。
     */
    private static BlockPos findStandSpot(ServerLevel level, Necromancer boss, BlockPos center) {
        for (int radius = 2; radius <= 4; radius++) {
            for (int i = 0; i < 8; i++) {
                double angle = (Math.PI * 2.0 / 8) * i + (radius % 2) * 0.35;
                int x = center.getX() + (int) Math.round(Math.cos(angle) * radius);
                int z = center.getZ() + (int) Math.round(Math.sin(angle) * radius);
                int y = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
                boss.moveTo(x + 0.5, y, z + 0.5);
                if (level.noCollision(boss)) {
                    return new BlockPos(x, y, z);
                }
            }
        }
        return null;
    }

    /** 附近任意玩家背包（含快捷栏）或地上掉落物中是否已有诛王剑。 */
    private static boolean kingSwordAlreadyAround(ServerLevel level, BlockPos pos) {
        for (ServerPlayer player : level.players()) {
            for (ItemStack stack : player.getInventory().items) {
                if (stack.is(ProtoItems.KING_SLAYER_SWORD.get())) {
                    return true;
                }
            }
        }
        AABB itemArea = new AABB(pos).inflate(SWORD_SEARCH_RADIUS);
        List<ItemEntity> drops = level.getEntitiesOfClass(ItemEntity.class, itemArea,
                item -> item.getItem().is(ProtoItems.KING_SLAYER_SWORD.get()));
        return !drops.isEmpty();
    }
}
