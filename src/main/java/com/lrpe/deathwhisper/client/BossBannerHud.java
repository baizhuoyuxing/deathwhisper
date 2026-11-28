package com.lrpe.deathwhisper.client;

import com.lrpe.deathwhisper.Deathwhisper;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/**
 * 首领登场大字：摄魂条填满时在屏幕中央短暂打出「没有人能阻止我！」。
 *
 * <p>时长由服务端下发的 tick 数决定（当前 40 tick = 2 秒）。显示期间
 * {@link SoulProgressHud} 保持满格定格，到期后两者同时消失：这里先解除定格再收起条子，
 * 最后由原版聊天区播报传送门坐标。
 */
@EventBusSubscriber(modid = Deathwhisper.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BossBannerHud {

    private static final ResourceLocation LAYER_ID =
            ResourceLocation.fromNamespaceAndPath(Deathwhisper.MODID, "boss_banner");

    /** 文字缩放倍数：原版字高 9px，放 3 倍约 27px，在 1080p 下足够醒目。 */
    private static final float TEXT_SCALE = 3.0F;
    /** 结尾淡出所用的 tick 数。 */
    private static final int FADE_OUT_TICKS = 8;
    /** 首领登场大字专用的展示字体（得意黑 Oblique，随包内置）。 */
    private static final ResourceLocation BANNER_FONT =
            ResourceLocation.fromNamespaceAndPath(Deathwhisper.MODID, "smiley_sans");

    private static String translateKey = null;
    private static long endGameTime = 0L;

    private BossBannerHud() {
    }

    @SubscribeEvent
    public static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(LAYER_ID, BossBannerHud::render);
    }

    /** 服务端横幅到达：记录语言键与截止时间，同时把摄魂条定格在满格。 */
    public static void show(String key, int ticks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || key == null || ticks <= 0) {
            return;
        }
        translateKey = key;
        endGameTime = mc.level.getGameTime() + ticks;
        SoulProgressHud.holdBar();
    }

    private static void render(GuiGraphics graphics, net.minecraft.client.DeltaTracker deltaTracker) {
        if (translateKey == null) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null
                || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) {
            return;
        }

        int remain = (int) (endGameTime - mc.level.getGameTime());
        if (remain <= 0) {
            translateKey = null;
            SoulProgressHud.releaseBar();
            return;
        }

        // 结尾按 tick 数淡出，避免硬切
        float alpha = remain >= FADE_OUT_TICKS ? 1.0F : remain / (float) FADE_OUT_TICKS;
        int color = (((int) (alpha * 255.0F)) << 24) | 0x8E1010;

        Font font = mc.font;
        Component text = Component.translatable(translateKey).withStyle(Style.EMPTY.withFont(BANNER_FONT));
        int screenW = graphics.guiWidth();
        int screenH = graphics.guiHeight();
        int textW = font.width(text);

        graphics.pose().pushPose();
        graphics.pose().translate(screenW / 2.0F, screenH * 0.38F, 0.0F);
        graphics.pose().scale(TEXT_SCALE, TEXT_SCALE, 1.0F);
        graphics.drawString(font, text, -textW / 2, -font.lineHeight / 2, color, true);
        graphics.pose().popPose();
    }
}
