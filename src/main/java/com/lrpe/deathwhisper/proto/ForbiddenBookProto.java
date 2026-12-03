package com.lrpe.deathwhisper.proto;

import com.lrpe.deathwhisper.invasion.PlayerRealmGate;
import com.lrpe.deathwhisper.network.OpenStoryBookPayload;
import com.lrpe.deathwhisper.story.StoryState;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

/**
 * 自定义物品（非原版 WRITTEN_BOOK）携带 {@link WrittenBookContent}，
 * 右键时由服务端推 {@link OpenStoryBookPayload}，客户端摊开一整篇不分页的长卷。
 *
 * <p>内页全部走 {@link Component#translatable} 的 key，随客户端语言切换；
 * 书名与作者在 {@link WrittenBookContent} 里是纯字符串、不吃 lang，故写成中英双语。
 *
 * <p>每次右键都会用最新 lang 重建内容并写回手持物品，使旧存档中已固化的书也能更新。
 */
public class ForbiddenBookProto extends Item {

    /** 正文总页数（page1 为无标题扉页，第 2 页起带章节标题）。 */
    private static final int PAGE_COUNT = 16;
    private static final Set<Integer> TITLED_PAGES =
            IntStream.rangeClosed(2, PAGE_COUNT).boxed().collect(Collectors.toUnmodifiableSet());

    public ForbiddenBookProto(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer
                && level instanceof ServerLevel serverLevel) {

            // 用当前版本的文本刷新这本书（旧物品 NBT 中固化的是成书时的内容）
            stack.set(DataComponents.WRITTEN_BOOK_CONTENT, createContent());
            serverPlayer.inventoryMenu.broadcastChanges();

            // 通关后：下蹲右键开关通往亡灵领域的门（未通关时仍然是翻书）
            if (player.isShiftKeyDown() && PlayerRealmGate.handle(serverLevel, serverPlayer)) {
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
            }
            // 不走原版翻页书，改为推一条「开书」包：客户端摊开整篇长卷，不分页
            PacketDistributor.sendToPlayer(serverPlayer, new OpenStoryBookPayload());

            // 首次右键打开书：开启全局模组流程（仅首次返回 true）
            if (StoryState.get(serverLevel).start()) {
                serverPlayer.displayClientMessage(
                        Component.translatable("deathwhisper.story.start").withStyle(ChatFormatting.DARK_PURPLE), true);
                serverLevel.playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                        SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 0.7f, 0.75f);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** 带样式的文本片段（按 key 取本地化文本）。 */
    private static Component line(String key, ChatFormatting... fmt) {
        return Component.translatable(key).withStyle(fmt);
    }

    /** 黑色加粗章节标题。 */
    private static Component heading(String key) {
        return Component.translatable(key).withStyle(ChatFormatting.BLACK, ChatFormatting.BOLD);
    }

    /** 黑色正文。 */
    private static Component body(String key) {
        return Component.translatable(key).withStyle(ChatFormatting.BLACK);
    }

    private static Filterable<Component> page(Component component) {
        return Filterable.passThrough(component);
    }

    /** 按当前 lang 构建全部书页。 */
    private static WrittenBookContent createContent() {
        List<Filterable<Component>> pages = new ArrayList<>();
        for (int i = 1; i <= PAGE_COUNT; i++) {
            String bodyKey = "book.deathwhisper.page" + i;
            if (TITLED_PAGES.contains(i)) {
                pages.add(page(Component.empty()
                        .append(heading(bodyKey + ".title"))
                        .append(body(bodyKey))));
            } else {
                // 扉页：紫色斜体
                pages.add(page(line(bodyKey, ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC)));
            }
        }

        // 书名与作者是纯字符串，无法走 lang，故写成中英双语
        return new WrittenBookContent(
                Filterable.passThrough("亡语残卷 / Soulwhisper Codex"),
                "最后的守秘人 / The Last Keeper", 0, pages, true);
    }

    /** 构造带完整故事的《亡语残卷》。 */
    public static ItemStack createBook() {
        ItemStack stack = new ItemStack(ProtoItems.FORBIDDEN_BOOK.get());
        stack.set(DataComponents.WRITTEN_BOOK_CONTENT, createContent());
        return stack;
    }
}
