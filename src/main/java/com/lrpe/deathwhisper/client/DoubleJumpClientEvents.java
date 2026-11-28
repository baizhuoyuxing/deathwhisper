package com.lrpe.deathwhisper.client;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.gear.QuadCondensationSword;
import com.lrpe.deathwhisper.network.DoubleJumpPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 客户端二段跳：空中（非刚起跳的那一帧）按下跳跃键的按下边沿时，向服务端请求二段跳。
 */
@EventBusSubscriber(modid = Deathwhisper.MODID, value = Dist.CLIENT)
public class DoubleJumpClientEvents {
    private static final Logger LOGGER = LoggerFactory.getLogger(Deathwhisper.MODID);

    private static boolean wasJumpDown = false;
    private static boolean wasOnGround = true;

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.screen != null) {
            wasJumpDown = false;
            wasOnGround = true;
            return;
        }
        boolean holdingSword = player.getMainHandItem().getItem() instanceof QuadCondensationSword
                || player.getOffhandItem().getItem() instanceof QuadCondensationSword;
        boolean jumpDown = mc.options.keyJump.isDown();
        boolean newPress = jumpDown && !wasJumpDown;
        // 上一 tick 仍在地面、本 tick 在空中 = 第一次起跳的那一帧，需排除以免误吞二段跳机会
        boolean justLeftGround = wasOnGround && !player.onGround();
        if (holdingSword && newPress && !player.onGround() && !justLeftGround) {
            LOGGER.info("[doublejump] client request sent (onGround={}, justLeftGround={})",
                    player.onGround(), justLeftGround);
            // 本地立即应用相同速度，保证客户端预测与服务端一致，避免服务端纠正时回弹
            net.minecraft.world.phys.Vec3 m = player.getDeltaMovement();
            player.setDeltaMovement(m.x, DoubleJumpPayload.JUMP_POWER, m.z);
            player.hasImpulse = true;
            PacketDistributor.sendToServer(DoubleJumpPayload.INSTANCE);
        }
        wasJumpDown = jumpDown;
        wasOnGround = player.onGround();
    }
}
