package com.lrpe.deathwhisper.story;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.proto.ForbiddenBookProto;
import com.lrpe.deathwhisper.proto.ProtoItems;
import java.util.Set;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * 开局引导：玩家第一次进入世界（出生）时，自动把《亡语残卷》放进背包。
 *
 * <p>替代旧版「傻子村民概率递书」。用玩家持久化数据里的
 * {@value #KEY_GIVEN} 保证每个玩家只发一次；若老存档玩家背包里已经有书
 * （例如从傻子村民处获得过），只补标记、不再重复发放。
 *
 * <p>注意：这里只负责发物品；剧情流程仍在玩家首次右键打开书时由
 * {@link StoryState#start()} 开启，避免玩家还没看就开始刷傀儡。
 */
@EventBusSubscriber(modid = Deathwhisper.MODID)
public final class StarterBookEvents {

    /** 玩家持久化 NBT 键：是否已发放过开局禁书。 */
    private static final String KEY_GIVEN = "deathwhisper_starter_book_given";

    private StarterBookEvents() {
    }

    @SubscribeEvent
    public static void onPlayerLoggedIn(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) {
            return;
        }

        CompoundTag data = player.getPersistentData();
        if (data.getBoolean(KEY_GIVEN)) {
            return;
        }
        data.putBoolean(KEY_GIVEN, true);

        // 老玩家可能已经通过傻子村民/创造栏拿过书：背包任意位置有就不再发
        if (player.getInventory().hasAnyOf(Set.of(ProtoItems.FORBIDDEN_BOOK.get()))) {
            return;
        }

        ItemStack book = ForbiddenBookProto.createBook();
        if (!player.getInventory().add(book)) {
            // 极端情况下背包满了（首次进入通常为空），掉在玩家脚下保证不丢
            player.drop(book, false);
        }

        player.displayClientMessage(
                Component.translatable("deathwhisper.story.received"), true);
        player.playSound(SoundEvents.BOOK_PAGE_TURN, 0.6f, 0.85f);
    }
}
