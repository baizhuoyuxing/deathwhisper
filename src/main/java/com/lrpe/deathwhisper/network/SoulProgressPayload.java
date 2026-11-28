package com.lrpe.deathwhisper.network;

import com.lrpe.deathwhisper.Deathwhisper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 摄魂进度同步：服务端每秒把 {@code SoulInvasionState} 的进度、阈值、阶段与可见性推给所有玩家，
 * 供客户端 HUD 画进度条。
 *
 * <p>{@code phase} 用枚举序数传，客户端只用来决定文案，不参与逻辑。
 */
public record SoulProgressPayload(int progress, int threshold, int phase, boolean visible)
        implements CustomPacketPayload {

    public static final Type<SoulProgressPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Deathwhisper.MODID, "soul_progress"));

    public static final StreamCodec<FriendlyByteBuf, SoulProgressPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VAR_INT, SoulProgressPayload::progress,
            ByteBufCodecs.VAR_INT, SoulProgressPayload::threshold,
            ByteBufCodecs.VAR_INT, SoulProgressPayload::phase,
            ByteBufCodecs.BOOL, SoulProgressPayload::visible,
            SoulProgressPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
