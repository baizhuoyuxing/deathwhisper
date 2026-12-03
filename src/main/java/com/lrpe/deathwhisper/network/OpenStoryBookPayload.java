package com.lrpe.deathwhisper.network;

import com.lrpe.deathwhisper.Deathwhisper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/**
 * 开书通知：服务端右键《亡语残卷》时推给该玩家，客户端收到后摊开整篇长卷。
 *
 * <p>不带任何正文，只有一句「翻书」；文案仍由客户端 lang 决定，换语言即时生效。
 */
public record OpenStoryBookPayload() implements CustomPacketPayload {

    public static final Type<OpenStoryBookPayload> TYPE =
            new Type<>(ResourceLocation.fromNamespaceAndPath(Deathwhisper.MODID, "open_story_book"));

    public static final StreamCodec<FriendlyByteBuf, OpenStoryBookPayload> STREAM_CODEC =
            StreamCodec.unit(new OpenStoryBookPayload());

    @Override
    public Type<? extends CustomPacketPayload> type() {
        return TYPE;
    }
}
