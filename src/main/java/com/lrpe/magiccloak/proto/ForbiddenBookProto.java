package com.lrpe.magiccloak.proto;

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
 * <p>第 2-7 页全部使用黑色（标题保留加粗）；扉页暗紫斜体、使命页金色。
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
            serverPlayer.connection.send(new ClientboundOpenBookPacket(hand));

            // 首次右键打开书：开启全局模组流程（仅首次返回 true）
            if (StoryState.get(serverLevel).start()) {
                serverPlayer.displayClientMessage(
                        Component.literal("亡语已在你耳边响起……").withStyle(ChatFormatting.DARK_PURPLE), true);
                serverLevel.playSound(null, serverPlayer.getX(), serverPlayer.getY(), serverPlayer.getZ(),
                        SoundEvents.WARDEN_HEARTBEAT, SoundSource.PLAYERS, 0.7f, 0.75f);
            }
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /** 带样式的文本片段。 */
    private static Component line(String text, ChatFormatting... fmt) {
        return Component.literal(text).withStyle(fmt);
    }

    /** 黑色加粗章节标题。 */
    private static Component heading(String text) {
        return Component.literal(text).withStyle(ChatFormatting.BLACK, ChatFormatting.BOLD);
    }

    /** 黑色正文。 */
    private static Component body(String text) {
        return Component.literal(text).withStyle(ChatFormatting.BLACK);
    }

    private static Filterable<Component> page(Component component) {
        return Filterable.passThrough(component);
    }

    /** 构造带完整故事的《魔法禁书目录》。 */
    public static ItemStack createBook() {
        List<Filterable<Component>> pages = List.of(
                // 第 1 页 · 扉页
                page(line(
                        "此书记载的，是被世人\n刻意遗忘的真相。\n\n若你只是偶然翻开，\n请立刻合上它——\n\n因为知晓亡语者，\n便再难置身事外。",
                        ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC)),

                // 第 2 页 · 四法师的时代
                page(Component.empty()
                        .append(heading("太古之初\n"))
                        .append(body(
                                "天地间有四位守护者。\n御风者行于云端，\n气息化为无尽长风；\n育林者令万物生长，\n所及之处尽是苍翠；\n掌火者以烈焰淬炼，\n驱散漫长寒夜；\n镇山者以磐石为骨，\n守护大地永不崩塌。\n\n风林火山，四灵同心，\n人间安宁。"))),

                // 第 3 页 · 裂缝
                page(Component.empty()
                        .append(heading("裂缝\n"))
                        .append(body(
                                "然而安宁骤然终结。\n苍穹裂开一道猩红缝隙，\n那是通往亡者世界的门。\n\n门后涌出无尽的亡灵，\n它们不知恐惧与疲倦，\n而率领它们的，\n是一名亡灵法师。"))),

                // 第 4 页 · 实力悬殊
                page(Component.empty()
                        .append(heading("悬殊\n"))
                        .append(body(
                                "无人知晓他从何而来，\n只知其力量足以令\n山河变色。\n\n四法师联手迎战，\n风刃被黑雾吞噬，\n烈焰在寒意中熄灭，\n林木枯萎，磐石崩裂。\n\n他们第一次明白——\n这敌人，无法被杀死。"))),

                // 第 5 页 · 牺牲与封印
                page(Component.empty()
                        .append(heading("牺牲\n"))
                        .append(body(
                                "既然无法消灭，\n便只能将其封印。\n\n四法师做出最后抉择，\n以自身元魂为锁链，\n将亡灵法师连同那道门，\n一同沉入深渊。\n\n封印铸成的刹那，\n四位守护者的身影，\n化作微光消散天地。"))),

                // 第 6 页 · 灵核心
                page(Component.empty()
                        .append(heading("灵核心\n"))
                        .append(body(
                                "他们的元魂并未消亡，\n而是凝结成四颗核心——\n风、林、火、山。\n\n它们散落世界各处，\n沉睡在前哨、废墟\n与地牢的深处，\n静待再度被人拾起。"))),

                // 第 7 页 · 复苏
                page(Component.empty()
                        .append(heading("复苏\n"))
                        .append(body(
                                "可封印并非永恒。\n\n如今主世界出现了\n亡灵傀儡，它们猎杀\n一切生灵，攫取灵魂，\n再投入小型传送门，\n喂养深渊中的首领。\n\n他正一点点复苏，\n当封印崩裂，\n亡灵大军将再度降临。"))),

                // 第 8 页 · 使命
                page(line(
                        "读到此页的你，\n便是被选中之人。\n\n寻回四颗灵核心，\n铸成四凝之剑。\n\n唯有此剑，能破开\n亡灵法师的不死之身。\n\n趁封印尚未崩裂，\n动身吧——\n这一次，亲手终结\n这一切。",
                        ChatFormatting.GOLD))
        );

        WrittenBookContent content = new WrittenBookContent(
                Filterable.passThrough("魔法禁书目录"), "最后的守秘人", 0, pages, true);
        ItemStack stack = new ItemStack(ProtoItems.FORBIDDEN_BOOK.get());
        stack.set(DataComponents.WRITTEN_BOOK_CONTENT, content);
        return stack;
    }
}
