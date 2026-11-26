package com.lrpe.magiccloak.invasion;

import com.lrpe.magiccloak.realm.RealmDimensions;
import com.lrpe.magiccloak.proto.ProtoEntities;
import com.lrpe.magiccloak.proto.ProtoItems;
import com.lrpe.magiccloak.undead.BlackguardTitan;
import com.lrpe.magiccloak.undead.SkeletalPterosaur;
import com.lrpe.magiccloak.undead.WraithArcher;
import com.mojang.logging.LogUtils;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;

/**
 * 结局演出：首领倒下之后，世界从「入侵」过渡到「终结」。
 *
 * <ol>
 *   <li>把入侵状态机推进到 {@link SoulInvasionState.Phase#FINISHED}，此后本模组的亡灵不再生成；</li>
 *   <li>聊天栏按间隔逐条播报首领留下的台词；</li>
 *   <li>领域侧的返回门开始放大（{@link RealmPortalEntity#beginCollapse()}），
 *       放大到极限时把玩家吞回主世界，随后抹掉所有入侵门。</li>
 * </ol>
 */
public final class EndingSequence {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** 首领倒下后到第一句台词的间隔（50 tick = 2.5 秒，留出战斗余韵）。 */
    private static final int FIRST_LINE_DELAY = 50;
    /** 台词之间的间隔（60 tick = 3 秒）。 */
    private static final int LINE_INTERVAL = 60;
    /** 最后一句台词播完后，再等多久开始推门（60 tick = 3 秒）。 */
    private static final int COLLAPSE_AFTER_LAST_LINE = 60;

    /** 首领台词的语言键，按顺序逐句播报。 */
    private static final List<String> LINES = List.of(
            "magiccloak.ending.line1",
            "magiccloak.ending.line2",
            "magiccloak.ending.line3",
            "magiccloak.ending.line4",
            "magiccloak.ending.line5",
            "magiccloak.ending.line6",
            "magiccloak.ending.line7",
            "magiccloak.ending.line8");

    /** 荒原整片区域的检索框（世界边界 1000×1000，这里留足余量）。 */
    private static final AABB REALM_AREA = new AABB(-1000.0, -256.0, -1000.0, 1000.0, 512.0, 1000.0);

    private EndingSequence() {
    }

    /** 首领阵亡时调用：结束入侵、播台词、启动传送门收束。 */
    public static void start(ServerLevel anyLevel) {
        MinecraftServer server = anyLevel.getServer();
        SoulInvasionState.get(server.overworld()).finish();

        // 首领倒下即刻清场：只清主世界的入侵潮。
        // 亡灵领域（死寂荒原）里的小怪保留，作为通关后仍可探索/刷取的区域；
        // 领域侧的返回门也留着，等演出收束时吞人。
        int removed = clearUndead(server.overworld());
        LOGGER.info("[Ending] 主世界清场 → 移除模组亡灵 {} 只（亡灵领域保留）", removed);
        // 主世界的入侵门当场关掉
        int closed = discardGates(server, RealmPortalEntity.GATE_OVERWORLD);
        LOGGER.info("[Ending] 关闭主世界入侵门 {} 道", closed);

        for (int i = 0; i < LINES.size(); i++) {
            String key = LINES.get(i);
            InvasionAnnouncer.schedule(server, FIRST_LINE_DELAY + i * LINE_INTERVAL, () -> broadcastLine(server, key));
        }
        // 五句台词全部播完、再留一拍余韵，才让门开始放大
        int collapseDelay = FIRST_LINE_DELAY + (LINES.size() - 1) * LINE_INTERVAL + COLLAPSE_AFTER_LAST_LINE;
        InvasionAnnouncer.schedule(server, collapseDelay, () -> beginCollapse(server));

        // 兜底：不管门有没有真的走完收束动画（区块没加载、门实体丢了、玩家提前离开），
        // 到点就把所有维度的门和亡灵强制清空，避免"演完了世界还脏着"
        int cleanupDelay = collapseDelay + RealmPortalEntity.COLLAPSE_TICKS + 60;
        InvasionAnnouncer.schedule(server, cleanupDelay, () -> finalCleanup(server));
    }

    /** 强制收尾：只兜底清主世界的亡灵、抹掉所有入侵门；亡灵领域的怪保留。 */
    private static void finalCleanup(MinecraftServer server) {
        int removed = clearUndead(server.overworld());
        if (removed > 0) {
            LOGGER.info("[Ending] 兜底清场主世界 → 移除 {} 只", removed);
        }
        int closed = discardGates(server, -1);
        LOGGER.info("[Ending] 兜底抹门 {} 道", closed);
    }

    /**
     * 调试用：只重放首领遗言与落幕旁白，不改入侵状态、不动传送门。
     *
     * <p>供 {@code /magiccloak ending} 调起，方便在不重打首领的前提下校对台词排版。
     */
    public static void replayLinesOnly(MinecraftServer server) {
        for (int i = 0; i < LINES.size(); i++) {
            String key = LINES.get(i);
            InvasionAnnouncer.schedule(server, FIRST_LINE_DELAY + i * LINE_INTERVAL,
                    () -> broadcastLine(server, key));
        }
        InvasionAnnouncer.schedule(server, FIRST_LINE_DELAY + LINES.size() * LINE_INTERVAL, () -> {
            broadcastStyled(server, "magiccloak.ending.epilogue", ChatFormatting.GRAY, ChatFormatting.ITALIC);
            broadcastStyled(server, "magiccloak.ending.hint", ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC);
        });
    }

    private static void broadcastLine(MinecraftServer server, String key) {
        broadcastStyled(server, key, ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC);
    }

    /** 让领域侧的返回门挪到台前 (0,44) 并开始放大。 */
    private static void beginCollapse(MinecraftServer server) {
        ServerLevel realm = server.getLevel(RealmDimensions.UNDEAD_REALM);
        if (realm == null) {
            return;
        }
        double gateY = RealmPortalEntity.surfaceY(realm, 0, ArenaBuilder.COLLAPSE_Z);
        List<RealmPortalEntity> gates = realm.getEntitiesOfClass(RealmPortalEntity.class, REALM_AREA,
                portal -> portal.getGateType() == RealmPortalEntity.GATE_REALM);

        if (gates.isEmpty()) {
            // 没有返回门（例如用刷怪蛋在荒原里试打）：直接在台前造一道，演出照常走完
            ServerLevel overworld = server.overworld();
            BlockPos spawn = overworld.getSharedSpawnPos();
            double backY = RealmPortalEntity.surfaceY(overworld, spawn.getX(), spawn.getZ());
            RealmPortalEntity gate = new RealmPortalEntity(ProtoEntities.REALM_PORTAL.get(), realm,
                    0.5, gateY, ArenaBuilder.COLLAPSE_Z + 0.5);
            gate.configure(RealmPortalEntity.GATE_REALM,
                    net.minecraft.world.level.Level.OVERWORLD,
                    spawn.getX() + 0.5, backY, spawn.getZ() + 0.5);
            realm.addFreshEntity(gate);
            gate.beginCollapse();
            return;
        }
        // 原本领域门在入口 (0,0)，距离王座 56 格超出吸取半径；先挪到台前再收束
        for (RealmPortalEntity gate : gates) {
            gate.moveTo(0.5, gateY, ArenaBuilder.COLLAPSE_Z + 0.5);
            gate.beginCollapse();
        }
    }

    /** 没有返回门时的兜底出口：直接送回主世界出生点附近。 */
    private static void fallbackExit(MinecraftServer server, ServerLevel realm) {
        InvasionAnnouncer.schedule(server, RealmPortalEntity.COLLAPSE_TICKS, () -> {
            ServerLevel overworld = server.overworld();
            BlockPos spawn = overworld.getSharedSpawnPos();
            double y = RealmPortalEntity.surfaceY(overworld, spawn.getX(), spawn.getZ());
            for (ServerPlayer player : realm.getPlayers(ServerPlayer::isAlive)) {
                teleportOut(player, overworld, spawn.getX() + 0.5, y, spawn.getZ() + 0.5);
            }
            // 亡灵领域的小怪保留，只抹门
            discardGates(server, -1);
        });
    }

    /** 传送门吞完玩家之后的收尾：捞回奖励、清主世界残怪、抹门，并补上落幕旁白。 */
    static void onSwallowed(ServerLevel realmLevel) {
        rescueSword(realmLevel);
        MinecraftServer server = realmLevel.getServer();
        // 只清主世界；亡灵领域的怪保留给通关后的自由探索/刷取
        clearUndead(server.overworld());
        LOGGER.info("[Ending] 吞噬完成，抹门 {} 道", discardGates(server, -1));

        // 落幕：先旁白，再留一拍给提示，避免两行同时刷屏
        broadcastStyled(server, "magiccloak.ending.epilogue", ChatFormatting.GRAY, ChatFormatting.ITALIC);
        InvasionAnnouncer.schedule(server, 60, () -> broadcastStyled(
                server, "magiccloak.ending.hint", ChatFormatting.DARK_GRAY, ChatFormatting.ITALIC));
    }

    /** 以指定样式向全服广播一条语言键文本。 */
    private static void broadcastStyled(MinecraftServer server, String key, ChatFormatting... styles) {
        Component line = Component.translatable(key).withStyle(styles);
        server.getPlayerList().broadcastSystemMessage(line, false);
    }

    /** 把落在荒原里的诛王剑收进玩家背包，避免剧情传送把唯一奖励留在关掉的维度里。 */
    private static void rescueSword(ServerLevel realm) {
        List<ServerPlayer> players = realm.getPlayers(ServerPlayer::isAlive);
        if (players.isEmpty()) {
            return;
        }
        List<ItemEntity> drops = realm.getEntitiesOfClass(
                ItemEntity.class, REALM_AREA,
                item -> item.isAlive() && item.getItem().is(ProtoItems.KING_SLAYER_SWORD.get()));
        if (drops.isEmpty()) {
            return;
        }
        // 只给一名玩家（就近者），避免多人时每人复制一份
        ServerPlayer receiver = players.get(0);
        double best = Double.MAX_VALUE;
        for (ServerPlayer player : players) {
            double dist = player.distanceToSqr(drops.get(0).getX(), drops.get(0).getY(), drops.get(0).getZ());
            if (dist < best) {
                best = dist;
                receiver = player;
            }
        }
        for (ItemEntity drop : drops) {
            receiver.getInventory().placeItemBackInInventory(drop.getItem().copy());
            drop.discard();
        }
    }

    /** 清掉指定维度里剩余的入侵亡灵（含翼龙），返回清掉的数量。 */
    private static int clearUndead(ServerLevel level) {
        List<Entity> undead = level.getEntitiesOfClass(Entity.class, REALM_AREA,
                entity -> entity instanceof UndeadPuppet
                        || entity instanceof WraithArcher
                        || entity instanceof BlackguardTitan
                        || entity instanceof SkeletalPterosaur);
        for (Entity entity : undead) {
            entity.discard();
        }
        return undead.size();
    }

    /**
     * 按门类型抹掉所有维度里的入侵门。
     *
     * @param gateType 只抹这一类门；传 {@code -1} 表示全部抹掉
     * @return 抹掉的门数量
     */
    private static int discardGates(MinecraftServer server, int gateType) {
        int closed = 0;
        for (ServerLevel level : server.getAllLevels()) {
            for (RealmPortalEntity portal : level.getEntitiesOfClass(RealmPortalEntity.class, REALM_AREA)) {
                if (gateType >= 0 && portal.getGateType() != gateType) {
                    continue;
                }
                portal.discard();
                closed++;
            }
        }
        return closed;
    }

    /** 跨维度传出（兜底出口用）。 */
    private static void teleportOut(ServerPlayer player, ServerLevel target, double x, double y, double z) {
        player.changeDimension(new DimensionTransition(
                target,
                new Vec3(x, y, z),
                Vec3.ZERO,
                player.getYRot(),
                player.getXRot(),
                DimensionTransition.PLAY_PORTAL_SOUND));
    }
}

