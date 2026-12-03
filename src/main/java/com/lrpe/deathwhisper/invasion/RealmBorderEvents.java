package com.lrpe.deathwhisper.invasion;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.realm.RealmDimensions;
import net.minecraft.network.protocol.game.ClientboundInitializeBorderPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.level.border.WorldBorder;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * 亡灵领域世界边界：把「亡灵领域」维度的世界边界锁定为以 (0,0) 为中心、
 * {@link #BORDER_SIZE_BLOCKS} 格见方的有限区域。
 *
 * <p>边界边长 1000 格，可活动范围为 -500 ~ +500。
 * 边界即原版 WorldBorder 条纹屏障，自带碰撞墙，越界后进入红色警告并受到边界伤害。
 *
 * <p><b>为何不用 LevelEvent.Load：</b>本版本 MinecraftServer 在为非主世界维度 post
 * {@code LevelEvent.Load} 时，误以 LevelStem 的 ResourceKey 去查以 Level 的 ResourceKey
 * 为键的 levels map，导致事件传入的 level 为 {@code null}，instanceof 判断永远失败。
 * 因此改为在每个服务器 tick 后用正确的 Level key 取出维度并做幂等校正。
 *
 * <p><b>客户端同步（关键）：</b>原版只对主世界调用
 * {@code PlayerList#addWorldborderListener}，非主世界维度的边界默认没有网络 listener，
 * 直接 setSize 不会向客户端发包；更关键的是，玩家登录或经传送门进入维度时，
 * {@code PlayerList#sendLevelInfo} 硬编码用<b>主世界</b>边界构造初始化包，
 * 会把客户端边界重置为默认大小。因此本类在每个 tick 对身处亡灵领域、尚未同步的玩家
 * 补发一次以亡灵领域边界构造的 {@link ClientboundInitializeBorderPacket}，纠正客户端；
 * 玩家离开维度或登出时清除标记，保证下次进入重新同步。
 *
 * <p>主世界与其他维度的边界不受影响；本监听器只作用于亡灵领域。
 */
@EventBusSubscriber(modid = Deathwhisper.MODID)
public class RealmBorderEvents {

    /** 边界边长（格）。 */
    public static final int BORDER_SIZE_BLOCKS = 1000;

    /** 边界中心坐标。 */
    public static final double CENTER_X = 0.0;
    public static final double CENTER_Z = 0.0;

    /** 越界后每格的伤害。 */
    private static final double DAMAGE_PER_BLOCK = 0.2;
    /** 边界外的安全缓冲（格），超出后开始结算伤害。 */
    private static final double DAMAGE_SAFE_ZONE = 0.0;
    /** 接近边界多少格时画面开始红色警告。 */
    private static final int WARNING_BLOCKS = 5;
    /** 边界收缩（此处为静态）提前警告时间。 */
    private static final int WARNING_TIME = 15;

    /** 浮点比较容差。 */
    private static final double EPSILON = 0.01;

    /**
     * 是否已给亡灵领域边界添加网络同步 listener。原版只在主世界调用
     * {@code PlayerList#addWorldborderListener}，非主世界维度默认没有该 listener，
     * 只补一次（重复添加会重复广播）。
     */
    private static boolean networkListenerAdded = false;

    /** 已向其客户端补发边界初始化包的玩家集合；离开维度或登出时移除。 */
    private static final Set<UUID> syncedPlayers = new HashSet<>();

    private static final Logger LOGGER = LoggerFactory.getLogger(Deathwhisper.MODID);

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        MinecraftServer server = event.getServer();
        // 维度尚未加载时 getLevel 返回 null，直接跳过（不强行加载维度）。
        ServerLevel realmLevel = server.getLevel(RealmDimensions.UNDEAD_REALM);
        if (realmLevel == null) {
            return;
        }

        // 补上原版为非主世界维度缺失的网络 listener，使边界变化可经 broadcastAll 下发。
        if (!networkListenerAdded) {
            server.getPlayerList().addWorldborderListener(realmLevel);
            networkListenerAdded = true;
            LOGGER.info("[RealmBorder] network listener attached to undead realm border");
        }

        WorldBorder border = realmLevel.getWorldBorder();
        boolean sizeWrong = Math.abs(border.getSize() - BORDER_SIZE_BLOCKS) > EPSILON;
        boolean centerWrong = Math.abs(border.getCenterX() - CENTER_X) > EPSILON
                || Math.abs(border.getCenterZ() - CENTER_Z) > EPSILON;

        // 服务端边界偏离目标时重设（保证服务端碰撞与伤害）；已正确则不动，避免重复动画。
        if (sizeWrong || centerWrong) {
            border.setCenter(CENTER_X, CENTER_Z);
            border.setSize(BORDER_SIZE_BLOCKS);
            border.setDamagePerBlock(DAMAGE_PER_BLOCK);
            border.setDamageSafeZone(DAMAGE_SAFE_ZONE);
            border.setWarningBlocks(WARNING_BLOCKS);
            border.setWarningTime(WARNING_TIME);
            LOGGER.info("[RealmBorder] server border applied: size={}", border.getSize());
        }

        // 对身处亡灵领域、尚未同步的玩家补发领域边界初始化包，纠正 sendLevelInfo 的覆盖。
        for (ServerPlayer player : realmLevel.players()) {
            if (syncedPlayers.add(player.getUUID())) {
                player.connection.send(new ClientboundInitializeBorderPacket(border));
                LOGGER.info("[RealmBorder] client border init sent to {}", player.getUUID());
            }
        }
    }

    @SubscribeEvent
    public static void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        LOGGER.info("[RealmBorder] dim change {} -> {} ({}), realmKey={}",
                event.getFrom().location(), event.getTo().location(),
                event.getEntity().getName().getString(), RealmDimensions.UNDEAD_REALM.location());
        // 离开亡灵领域：清除标记，下次进入时重新补发。
        if (event.getFrom() == RealmDimensions.UNDEAD_REALM) {
            syncedPlayers.remove(event.getEntity().getUUID());
        }
        // 进入亡灵领域：整个存档只在「第一次有人踏进来」时清扫一次掉落物。
        // 之后不再清——玩家自己丢下的东西必须留得住。
        if (event.getTo() == RealmDimensions.UNDEAD_REALM && event.getEntity() instanceof ServerPlayer player) {
            MinecraftServer server = player.getServer();
            ServerLevel realm = server == null ? null : server.getLevel(RealmDimensions.UNDEAD_REALM);
            if (server != null && realm != null) {
                SoulInvasionState state = SoulInvasionState.get(server.overworld());
                if (!state.hasRealmSwept()) {
                    int removed = clearDroppedItems(realm);
                    state.markRealmSwept();
                    player.displayClientMessage(
                            net.minecraft.network.chat.Component
                                    .translatable("deathwhisper.realm.items_swept", removed)
                                    .withStyle(net.minecraft.ChatFormatting.DARK_PURPLE), true);
                }
            }
        }
    }

    /**
     * 清掉亡灵领域里所有掉落的物品实体（历代死亡遗物、玩家丢下的东西）。
     *
     * <p>只在整份存档「第一次」有玩家进入亡灵领域时调用一次，由
     * {@link SoulInvasionState#hasRealmSwept()} 记账，避免老存档第一次打开时遍地遗物。
     *
     * @return 清除数量
     */
    public static int clearDroppedItems(ServerLevel realm) {
        int removed = 0;
        for (net.minecraft.world.entity.Entity entity : realm.getAllEntities()) {
            if (entity instanceof ItemEntity item) {
                item.discard();
                removed++;
            }
        }
        LOGGER.info("[RealmBorder] 清扫掉落物 {} 件", removed);
        return removed;
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        syncedPlayers.remove(event.getEntity().getUUID());
    }
}

