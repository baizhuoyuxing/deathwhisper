package com.lrpe.magiccloak.network;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.gear.QuadCondensationSword;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 网络包注册：二段跳请求（客户端 → 服务端）。
 */
@EventBusSubscriber(modid = MagicCloak.MODID, bus = EventBusSubscriber.Bus.MOD)
public class ModNetworking {
    private static final Logger LOGGER = LoggerFactory.getLogger(MagicCloak.MODID);

    /** 已使用二段跳的玩家（落地后由 tick 事件清除）。 */
    private static final Set<UUID> USED_DOUBLE_JUMP = new HashSet<>();

    public static boolean hasUsedDoubleJump(UUID id) {
        return USED_DOUBLE_JUMP.contains(id);
    }

    public static void setUsedDoubleJump(UUID id, boolean used) {
        if (used) {
            USED_DOUBLE_JUMP.add(id);
        } else {
            USED_DOUBLE_JUMP.remove(id);
        }
    }

    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        event.registrar("1")
                .playToServer(DoubleJumpPayload.TYPE, DoubleJumpPayload.STREAM_CODEC, ModNetworking::handleDoubleJump);
    }

    private static void handleDoubleJump(DoubleJumpPayload payload, IPayloadContext context) {
        var player = context.player();
        boolean holdingSword = player.getMainHandItem().getItem() instanceof QuadCondensationSword
                || player.getOffhandItem().getItem() instanceof QuadCondensationSword;
        boolean used = hasUsedDoubleJump(player.getUUID());
        LOGGER.info("[doublejump] server received: holding={}, onGround={}, alreadyUsed={}",
                holdingSword, player.onGround(), used);
        if (!holdingSword || player.onGround() || used) {
            return;
        }
        Vec3 motion = player.getDeltaMovement();
        player.setDeltaMovement(motion.x, DoubleJumpPayload.JUMP_POWER, motion.z);
        player.hurtMarked = true;
        player.hasImpulse = true;
        setUsedDoubleJump(player.getUUID(), true);
        LOGGER.info("[doublejump] server applied upward velocity {}", DoubleJumpPayload.JUMP_POWER);
    }
}
