package com.lrpe.deathwhisper.invasion;

import com.lrpe.deathwhisper.proto.ProtoEntities;
import com.lrpe.deathwhisper.realm.RealmDimensions;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/**
 * 通关后的「荒原之门」：用《亡语残卷》下蹲右键，在面前开一对通往亡灵领域的门；
 * 再下蹲右键一次，把自己开出的那对门收回去。
 *
 * <p>前置条件：入侵状态机已进入 {@link SoulInvasionState#isFinished()}（首领已倒下、
 * 结局演出已结束）。未通关时下蹲右键仍然是普通翻书。
 *
 * <p>与入侵期由剧情自动建立的门区分方式：本类创建的门会打上
 * {@link RealmPortalEntity#markPlayerMade(java.util.UUID)} 标记，关闭时只回收
 * 属于该玩家的门，不会误删剧情门。
 *
 * <p>安全阀：领域里还有玩家时不关闭，避免把人锁在荒原里；也只在主世界开/关。
 */
public final class PlayerRealmGate {

    /** 门与玩家的水平距离（格）。门平面厚 1 格，留 3 格避免开门瞬间就被吸走。 */
    private static final int GATE_DISTANCE = 3;

    /** 检索全维度门实体用的宽松包围盒（世界边界 1000×1000，足够覆盖）。 */
    private static final AABB EVERYWHERE = new AABB(-2000.0, -512.0, -2000.0, 2000.0, 512.0, 2000.0);

    private PlayerRealmGate() {
    }

    /** 下蹲右键的入口：已通关则开/关，返回 {@code true} 表示这次点击由本机制处理。 */
    public static boolean handle(ServerLevel level, ServerPlayer player) {
        SoulInvasionState state = SoulInvasionState.get(level);
        if (!state.isFinished()) {
            return false;
        }

        // 只在主世界开关；领域内用书仍是翻书
        if (!level.dimension().equals(Level.OVERWORLD)) {
            player.displayClientMessage(
                    Component.translatable("deathwhisper.gate.blocked.dimension")
                            .withStyle(ChatFormatting.DARK_PURPLE), true);
            return true;
        }

        if (hasOwnGate(level, player)) {
            close(level, player);
        } else {
            open(level, player);
        }
        return true;
    }

    /** 是否已开着属于自己的门（主世界侧，64 格内）。 */
    private static boolean hasOwnGate(ServerLevel overworld, ServerPlayer player) {
        return !overworld.getEntitiesOfClass(RealmPortalEntity.class,
                player.getBoundingBox().inflate(64.0),
                gate -> gate.isPlayerMade() && player.getUUID().equals(gate.getOwnerUuid())).isEmpty();
    }

    private static void open(ServerLevel overworld, ServerPlayer player) {
        ServerLevel realm = overworld.getServer().getLevel(RealmDimensions.UNDEAD_REALM);
        if (realm == null) {
            player.displayClientMessage(
                    Component.translatable("deathwhisper.gate.blocked.no_realm")
                            .withStyle(ChatFormatting.DARK_PURPLE), true);
            return;
        }

        // 门放在玩家面前 3 格，高度取真实地表
        BlockPos feet = player.blockPosition();
        int gx = feet.getX() + player.getDirection().getStepX() * GATE_DISTANCE;
        int gz = feet.getZ() + player.getDirection().getStepZ() * GATE_DISTANCE;
        double gy = RealmPortalEntity.surfaceY(overworld, gx, gz);

        // 落点沿 z 方向错开 LANDING_OFFSET，避免落地即被反向传送
        int landShift = (int) Math.floor(0.5 + RealmPortalEntity.LANDING_OFFSET);
        double backY = RealmPortalEntity.surfaceY(overworld, gx, gz + landShift);

        // 领域侧门沿用本存档已经选定的到达点（入侵门建门时随机挑的那处），没有就回退北广场
        SoulInvasionState state = SoulInvasionState.get(overworld);
        int ax = state.hasArrivalPoint() ? state.getArrivalX() : ArenaBuilder.ARRIVAL_GATE_X;
        int az = state.hasArrivalPoint() ? state.getArrivalZ() : ArenaBuilder.ARRIVAL_GATE_Z;
        double arrivalLandZ = az + 0.5 + RealmPortalEntity.LANDING_OFFSET;
        double realmGateY = RealmPortalEntity.surfaceY(realm, ax, az);
        double realmLandY = RealmPortalEntity.surfaceY(realm, ax, az + landShift);

        // 主世界侧：进入亡灵领域
        RealmPortalEntity overworldGate = new RealmPortalEntity(
                ProtoEntities.REALM_PORTAL.get(), overworld, gx + 0.5, gy, gz + 0.5);
        overworldGate.configure(RealmPortalEntity.GATE_OVERWORLD, RealmDimensions.UNDEAD_REALM,
                ax + 0.5, realmLandY, arrivalLandZ);
        overworldGate.markPlayerMade(player.getUUID());
        overworld.addFreshEntity(overworldGate);

        // 领域侧：返回主世界，落点在门南侧、门体碰撞箱之外
        RealmPortalEntity realmGate = new RealmPortalEntity(
                ProtoEntities.REALM_PORTAL.get(), realm, ax + 0.5, realmGateY, az + 0.5);
        realmGate.configure(RealmPortalEntity.GATE_REALM, Level.OVERWORLD,
                gx + 0.5, backY, gz + 0.5 + RealmPortalEntity.LANDING_OFFSET);
        realmGate.markPlayerMade(player.getUUID());
        realm.addFreshEntity(realmGate);

        overworld.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.END_PORTAL_SPAWN, SoundSource.PLAYERS, 0.7f, 0.6f);
        player.displayClientMessage(
                Component.translatable("deathwhisper.gate.opened", gx, (int) Math.round(gy), gz)
                        .withStyle(ChatFormatting.DARK_PURPLE), true);
    }

    private static void close(ServerLevel overworld, ServerPlayer player) {
        ServerLevel realm = overworld.getServer().getLevel(RealmDimensions.UNDEAD_REALM);
        // 避免把别的玩家锁在荒原里
        if (realm != null && !realm.getPlayers(ServerPlayer::isAlive).isEmpty()) {
            player.displayClientMessage(
                    Component.translatable("deathwhisper.gate.blocked.realm_occupied")
                            .withStyle(ChatFormatting.DARK_PURPLE), true);
            return;
        }

        int closed = 0;
        for (ServerLevel level : overworld.getServer().getAllLevels()) {
            List<RealmPortalEntity> gates = level.getEntitiesOfClass(RealmPortalEntity.class, EVERYWHERE,
                    gate -> gate.isPlayerMade() && player.getUUID().equals(gate.getOwnerUuid()));
            for (RealmPortalEntity gate : gates) {
                gate.discard();
                closed++;
            }
        }

        if (closed == 0) {
            player.displayClientMessage(
                    Component.translatable("deathwhisper.gate.blocked.not_found")
                            .withStyle(ChatFormatting.DARK_PURPLE), true);
            return;
        }

        overworld.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.END_PORTAL_FRAME_FILL, SoundSource.PLAYERS, 0.8f, 0.6f);
        player.displayClientMessage(
                Component.translatable("deathwhisper.gate.closed")
                        .withStyle(ChatFormatting.DARK_PURPLE), true);
    }
}
