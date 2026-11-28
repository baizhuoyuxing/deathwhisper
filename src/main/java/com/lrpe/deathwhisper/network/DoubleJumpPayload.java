package com.lrpe.deathwhisper.network;

import com.lrpe.deathwhisper.Deathwhisper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 二段跳请求：客户端在空中按下跳跃键时发送，无附加数据，仅作信号。
 */
public record DoubleJumpPayload() implements CustomPacketPayload {
    /** 二段跳向上速度，与原版一段跳基础值 LivingEntity.BASE_JUMP_POWER 保持一致，客户端与服务端共用。 */
    public static final double JUMP_POWER = 0.42;

    public static final DoubleJumpPayload INSTANCE = new DoubleJumpPayload();
    public static final Type<DoubleJumpPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Deathwhisper.MODID, "double_jump"));
    public static final StreamCodec<FriendlyByteBuf, DoubleJumpPayload> STREAM_CODEC =
            StreamCodec.unit(INSTANCE);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
