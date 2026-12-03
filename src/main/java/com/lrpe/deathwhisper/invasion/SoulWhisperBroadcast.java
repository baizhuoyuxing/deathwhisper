package com.lrpe.deathwhisper.invasion;

import com.lrpe.deathwhisper.Deathwhisper;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

/**
 * 摄魂条节点旁白：进度跨过 30% / 60% / 95% 时，向所有在线玩家播一句"不属于这个世界的声音"。
 *
 * <p>三段语气是递进的：30% 是远处的低语（灰斜体），60% 是贴到耳边（紫斜体），
 * 95% 是压着嗓子的驱赶（暗红加粗）。节点记录在 {@link SoulInvasionState#advanceMilestone()}，
 * 只增不减、写入存档，重开存档或削减灵魂都不会重播。
 */
@EventBusSubscriber(modid = Deathwhisper.MODID)
public final class SoulWhisperBroadcast {

    /** 三段旁白的 lang 键，下标即节点档位（1 起）。 */
    private static final String[] KEYS = {
            "",
            "deathwhisper.soul.whisper.30",
            "deathwhisper.soul.whisper.60",
            "deathwhisper.soul.whisper.95"
    };

    private SoulWhisperBroadcast() {
    }

    @SubscribeEvent
    public static void onServerTick(ServerTickEvent.Post event) {
        if (event.getServer().getTickCount() % 20 != 0) {
            return;
        }
        ServerLevel overworld = event.getServer().overworld();
        SoulInvasionState state = SoulInvasionState.get(overworld);
        int level = state.advanceMilestone();
        if (level <= 0) {
            return;
        }
        List<ServerPlayer> players = event.getServer().getPlayerList().getPlayers();
        for (ServerPlayer player : players) {
            player.sendSystemMessage(line(level));
            playWhisper(player, level);
        }
    }

    /** 按档位给出不同字色的那一句。 */
    private static Component line(int level) {
        Component text = Component.translatable(KEYS[level]);
        return switch (level) {
            case 1 -> text.copy().withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
            case 2 -> text.copy().withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC);
            default -> text.copy().withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD);
        };
    }

    /** 每段配一个就地播放的音效，让旁白有"从耳边来"的方向感。 */
    private static void playWhisper(ServerPlayer player, int level) {
        switch (level) {
            case 1 -> player.level().playSound(null, player.blockPosition(),
                    SoundEvents.SOUL_ESCAPE.value(), SoundSource.AMBIENT, 0.45F, 0.55F);
            case 2 -> player.level().playSound(null, player.blockPosition(),
                    SoundEvents.AMBIENT_CAVE.value(), SoundSource.AMBIENT, 0.7F, 0.8F);
            default -> player.level().playSound(null, player.blockPosition(),
                    SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 0.5F, 1.15F);
        }
    }
}
