package com.lrpe.deathwhisper.client;

import com.lrpe.deathwhisper.Deathwhisper;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

/**
 * 《亡语残卷》全篇阅读界面：一整张纸、一段连续正文、滚轮往下读，
 * 不分页、不显示页码，翻到底就是最后一个字。
 *
 * <p>正文依旧是 lang 里那 16 个 {@code book.deathwhisper.pageN}，只是这里把它们
 * 首尾相接排成一条长卷；书名与「最后的守秘人」落在页眉，页脚只留一行翻动提示。
 */
public class StoryBookScreen extends Screen {

    /** 与 {@code ForbiddenBookProto} 的正文页数保持一致。 */
    private static final int PAGE_COUNT = 16;

    /** 每行高度（字体 9px + 1px 行距）。 */
    private static final int LINE_H = 10;
    /** 页眉占用高度（书名 + 作者 + 分隔线）。 */
    private static final int HEADER_H = 44;
    /** 页脚提示占用高度。 */
    private static final int FOOTER_H = 20;
    private static final int PAD_X = 18;
    /** 滚动条宽度。 */
    private static final int BAR_W = 3;

    private static final int PAPER = 0xFFE9DDC4;
    private static final int PAPER_EDGE = 0xFFD6C39B;
    private static final int FRAME_OUTER = 0xFF33230F;
    private static final int FRAME_INNER = 0xFF8A6A38;
    private static final int TITLE_COLOR = 0xFF4E3410;
    private static final int MUTED_COLOR = 0xFF7C6740;
    private static final int INK_COLOR = 0xFF221A10;
    private static final int BAR_TRACK = 0xFFCBB99A;
    private static final int BAR_THUMB = 0xFF6B4E24;

    private final List<FormattedCharSequence> lines = new ArrayList<>();
    private int panelX;
    private int panelY;
    private int panelW;
    private int panelH;
    private int viewX;
    private int viewY;
    private int viewW;
    private int viewH;
    private double scroll;

    public StoryBookScreen() {
        super(Component.translatable("deathwhisper.book.screen.title"));
    }

    /** 由网络包触发：服务端说「翻书」，客户端把这张长卷摊开。 */
    public static void open() {
        Minecraft.getInstance().setScreen(new StoryBookScreen());
    }

    @Override
    protected void init() {
        this.panelW = Math.min(this.width - 40, 620);
        this.panelH = this.height - 24;
        this.panelX = (this.width - this.panelW) / 2;
        this.panelY = (this.height - this.panelH) / 2;

        this.viewX = this.panelX + PAD_X;
        this.viewY = this.panelY + HEADER_H;
        this.viewW = this.panelW - PAD_X * 2 - (BAR_W + 6);
        this.viewH = this.panelH - HEADER_H - FOOTER_H;

        this.lines.clear();
        this.buildLines();
        this.scroll = 0.0;
    }

    /** 把 16 页正文接成一条长卷：章节标题加粗，扉页紫色斜体，段间留一行空。 */
    private void buildLines() {
        for (int i = 1; i <= PAGE_COUNT; i++) {
            String key = "book.deathwhisper.page" + i;
            if (i > 1) {
                addWrapped(Component.translatable(key + ".title").getString(),
                        Style.EMPTY.withBold(true).withColor(ChatFormatting.BLACK));
            }
            addWrapped(Component.translatable(key).getString(),
                    i == 1
                            ? Style.EMPTY.withItalic(true).withColor(ChatFormatting.DARK_PURPLE)
                            : Style.EMPTY.withColor(ChatFormatting.BLACK));
            if (i < PAGE_COUNT) {
                this.lines.add(FormattedCharSequence.EMPTY);
            }
        }
    }

    /** 逐段交给字体折行，保留原文的手动换行与空行。 */
    private void addWrapped(String raw, Style style) {
        if (raw == null || raw.isEmpty()) {
            this.lines.add(FormattedCharSequence.EMPTY);
            return;
        }
        for (String paragraph : raw.split("\n", -1)) {
            if (paragraph.isBlank()) {
                this.lines.add(FormattedCharSequence.EMPTY);
            } else {
                this.lines.addAll(this.font.split(Component.literal(paragraph).withStyle(style), this.viewW));
            }
        }
    }

    private double maxScroll() {
        return Math.max(0, this.lines.size() * LINE_H - this.viewH);
    }

    private void scrollBy(double delta) {
        this.scroll = Mth.clamp(this.scroll + delta, 0.0, this.maxScroll());
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        // 全屏压暗
        guiGraphics.fill(0, 0, this.width, this.height, 0xC00A0603);

        // 外框 + 纸面 + 内框
        guiGraphics.fill(this.panelX - 3, this.panelY - 3,
                this.panelX + this.panelW + 3, this.panelY + this.panelH + 3, FRAME_OUTER);
        guiGraphics.fill(this.panelX, this.panelY,
                this.panelX + this.panelW, this.panelY + this.panelH, PAPER);
        guiGraphics.fill(this.panelX + 5, this.panelY + 5,
                this.panelX + this.panelW - 5, this.panelY + 6, FRAME_INNER);
        guiGraphics.fill(this.panelX + 5, this.panelY + this.panelH - 6,
                this.panelX + this.panelW - 5, this.panelY + this.panelH - 5, FRAME_INNER);

        // 页眉
        int centerX = this.panelX + this.panelW / 2;
        guiGraphics.drawCenteredString(this.font, this.title, centerX, this.panelY + 12, TITLE_COLOR);
        guiGraphics.drawCenteredString(this.font,
                Component.translatable("deathwhisper.book.screen.author"),
                centerX, this.panelY + 26, MUTED_COLOR);
        guiGraphics.fill(this.viewX, this.panelY + HEADER_H - 6,
                this.viewX + this.viewW, this.panelY + HEADER_H - 5, FRAME_INNER);

        // 正文（裁剪在阅读区里，随滚轮上下滑动）
        guiGraphics.enableScissor(this.viewX, this.viewY, this.viewX + this.viewW, this.viewY + this.viewH);
        int y = this.viewY - (int) this.scroll;
        for (FormattedCharSequence line : this.lines) {
            if (y + LINE_H >= this.viewY && y <= this.viewY + this.viewH) {
                guiGraphics.drawString(this.font, line, this.viewX, y, INK_COLOR, false);
            }
            y += LINE_H;
        }
        guiGraphics.disableScissor();

        // 滚动条
        double max = this.maxScroll();
        if (max > 0) {
            int barX = this.viewX + this.viewW + 6;
            guiGraphics.fill(barX, this.viewY, barX + BAR_W, this.viewY + this.viewH, BAR_TRACK);
            int contentH = this.lines.size() * LINE_H;
            int thumbH = Math.max(16, (int) (this.viewH * (this.viewH / (double) contentH)));
            int thumbY = this.viewY + (int) ((this.viewH - thumbH) * (this.scroll / max));
            guiGraphics.fill(barX, thumbY, barX + BAR_W, thumbY + thumbH, BAR_THUMB);
        }

        // 页脚提示
        guiGraphics.drawCenteredString(this.font,
                Component.translatable("deathwhisper.book.screen.hint"),
                centerX, this.panelY + this.panelH - 13, MUTED_COLOR);
        // 注意：不能再调 super.render()。它会在最后画一遍菜单底衬，
        // 把上面整篇正文压成一片灰糊（第一次实机就是这个症状）。
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        this.scrollBy(-scrollY * LINE_H * 2.0);
        return true;
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_UP) {
            this.scrollBy(-LINE_H * 3.0);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_DOWN) {
            this.scrollBy(LINE_H * 3.0);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_PAGE_UP) {
            this.scrollBy(-this.viewH);
            return true;
        }
        if (keyCode == GLFW.GLFW_KEY_PAGE_DOWN) {
            this.scrollBy(this.viewH);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    /** 读书时不冻结世界。 */
    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
