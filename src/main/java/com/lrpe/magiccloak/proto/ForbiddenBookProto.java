package com.lrpe.magiccloak.proto;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundOpenBookPacket;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.Filterable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.WrittenBookContent;
import net.minecraft.world.level.Level;

import java.util.ArrayList;
import java.util.List;

/**
 * 阶段 0 验证：自定义物品（非原版 WRITTEN_BOOK）携带 {@link WrittenBookContent}，
 * 右键时由服务端手动发送 {@link ClientboundOpenBookPacket} 打开翻页界面。
 *
 * <p>背景：ServerPlayer.openItemGui 硬编码只对 Items.WRITTEN_BOOK 发包；
 * 而客户端 BookViewScreen.BookAccess.fromItem 只看 WRITTEN_BOOK_CONTENT 组件、不看物品类型，
 * 因此自定义物品 + 手动发包即可正常打开。
 */
public class ForbiddenBookProto extends Item {
    public ForbiddenBookProto(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && player instanceof ServerPlayer serverPlayer) {
            serverPlayer.connection.send(new ClientboundOpenBookPacket(hand));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** 构造带多页内容的测试书堆（验证用）。 */
    public static ItemStack createBook() {
        List<Filterable<Component>> pages = new ArrayList<>();
        pages.add(Filterable.passThrough(Component.literal("【第一页】这是自定义物品成书的验证。")));
        pages.add(Filterable.passThrough(Component.literal("第二页：风、林、火、山，四位远古法师。")));
        pages.add(Filterable.passThrough(
                Component.literal("第三页：亡灵法师被封印，元魂化作四核心散落世界。")
                        .withStyle(ChatFormatting.DARK_PURPLE)));
        WrittenBookContent content = new WrittenBookContent(
                Filterable.passThrough("魔法禁书目录"), "远古记录者", 0, pages, true);
        ItemStack stack = new ItemStack(ProtoItems.FORBIDDEN_BOOK.get());
        stack.set(DataComponents.WRITTEN_BOOK_CONTENT, content);
        return stack;
    }
}
