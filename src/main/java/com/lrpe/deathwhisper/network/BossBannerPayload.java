package com.lrpe.deathwhisper.network;

import com.lrpe.deathwhisper.Deathwhisper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 首领登场横幅：服务端在摄魂条填满的瞬间推给全体玩家，客户端在屏幕中央打出大字。
 *
 * <p>{@code translateKey} 只传语言键，实际文案由 lang 决定；
 * {@code ticks} 是显示时长（20 tick = 1 秒），到期后客户端自行收起。
 */
public record BossBannerPayload(String translateKey, int ticks) implements CustomPacketPayload {

    public static final Type<BossBannerPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Deathwhisper.MODID, "boss_banner"));

    public static final StreamCodec<FriendlyByteBuf, BossBannerPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.STRING_UTF8, BossBannerPayload::translateKey,
            ByteBufCodecs.VAR_INT, BossBannerPayload::ticks,
            BossBannerPayload::new);

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
