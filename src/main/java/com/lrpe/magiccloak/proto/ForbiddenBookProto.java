package com.lrpe.magiccloak.proto;

import com.lrpe.magiccloak.invasion.PlayerRealmGate;
import com.lrpe.magiccloak.story.StoryState;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundOpenBookPacket;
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

import java.util.List;

/**
 * 阶段 0 验证：自定义物品（非原版 WRITTEN_BOOK）携带 {@link WrittenBookContent}，
 * 右键时由服务端手动发送 {@link ClientboundOpenBookPacket} 打开翻页界面。
 *
 * <p>背景：ServerPlayer.openItemGui 硬编码只对 Items.WRITTEN_BOOK 发包；
 * 而客户端 BookViewScreen.BookAccess.fromItem 只看 WRITTEN_BOOK_CONTENT 组件、不看物品类型，
 * 因此自定义物品 + 手动发包即可正常打开。
 *
 * <p>本地化：内页全部走 {@link Component#translatable} 的 key，随客户端语言切换；
 * 书名与作者在 {@link WrittenBookContent} 里是纯字符串、不吃 lang，所以写成中英双语。
 */
public class ForbiddenBookProto extends Item {
    public ForbiddenBookProto(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer
                && level instanceof ServerLevel serverLevel) {
            // 通关后：下蹲右键开关通往亡灵领域的门（未通关时仍然是翻书）
            if (player.isShiftKeyDown() && PlayerRealmGate.handle(serverLevel, serverPlayer)) {
                return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
            }
            serverPlayer.connection.send(new ClientboundOpenBookPacket(hand));

            // 首次右键打开书：开启全局模组流程（仅首次返回 true）
            if (StoryState.get(serverLevel).start()) {
                serverPlayer.displayClientMessage(
                        Component.translatable("magiccloak.story.start").withStyle(ChatFormatting.DARK_PURPLE), true);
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

    /** 构造带完整故事的《亡语残卷》。 */
    public static ItemStack createBook() {
        List<Filterable<Component>> pages = List.of(
                // 第 1 页 · 扉页
                page(line("book.magiccloak.page1", ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC)),

                // 第 2 页 · 四法师的时代
                page(Component.empty()
                        .append(heading("book.magiccloak.page2.title"))
                        .append(body("book.magiccloak.page2"))),

                // 第 3 页 · 裂缝
                page(Component.empty()
                        .append(heading("book.magiccloak.page3.title"))
                        .append(body("book.magiccloak.page3"))),

                // 第 4 页 · 实力悬殊
                page(Component.empty()
                        .append(heading("book.magiccloak.page4.title"))
                        .append(body("book.magiccloak.page4"))),

                // 第 5 页 · 牺牲与封印
                page(Component.empty()
                        .append(heading("book.magiccloak.page5.title"))
                        .append(body("book.magiccloak.page5"))),

                // 第 6 页 · 灵核心
                page(Component.empty()
                        .append(heading("book.magiccloak.page6.title"))
                        .append(body("book.magiccloak.page6"))),

                // 第 7 页 · 复苏
                page(Component.empty()
                        .append(heading("book.magiccloak.page7.title"))
                        .append(body("book.magiccloak.page7"))),

                // 第 8 页 · 使命
                page(line("book.magiccloak.page8", ChatFormatting.GOLD))
        );

        // 书名与作者是纯字符串，无法走 lang，故写成中英双语
        WrittenBookContent content = new WrittenBookContent(
                Filterable.passThrough("亡语残卷 / Soulwhisper Codex"),
                "最后的守秘人 / The Last Keeper", 0, pages, true);
        ItemStack stack = new ItemStack(ProtoItems.FORBIDDEN_BOOK.get());
        stack.set(DataComponents.WRITTEN_BOOK_CONTENT, content);
        return stack;
    }
}
