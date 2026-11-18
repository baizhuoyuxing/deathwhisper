package com.lrpe.magiccloak.client;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.invasion.SoulInvasionState;
import com.lrpe.magiccloak.network.SoulProgressPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/**
 * 摄魂进度 HUD：屏幕顶部居中的青蓝色进度条，展示亡灵傀儡已摄取的魂魄数。
 *
 * <p>只在收集期且进度大于 0 时出现；数值由服务端每秒推送的 {@link SoulProgressPayload} 更新。
 * 画在任何原版 HUD 之上（{@code registerAboveAll}），F3 或隐藏 HUD 时不画。
 */
@EventBusSubscriber(modid = MagicCloak.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SoulProgressHud {

    private static final ResourceLocation LAYER_ID =
            ResourceLocation.fromNamespaceAndPath(MagicCloak.MODID, "soul_progress");

    /** 魂火主色，与 buff 图标一致。 */
    private static final int SOUL_CYAN = 0xFF3FE6FF;
    private static final int SOUL_CYAN_DIM = 0xFF1E6E80;
    private static final int FRAME_DARK = 0xCC000000;
    private static final int TRACK_BG = 0xFF101820;

    private static int progress = 0;
    private static int threshold = SoulInvasionState.INVASION_THRESHOLD;
    private static boolean visible = false;

    private SoulProgressHud() {
    }

    @SubscribeEvent
    public static void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(LAYER_ID, SoulProgressHud::render);
    }

    /** 服务端包到达时更新显示状态。 */
    public static void update(SoulProgressPayload payload) {
        progress = payload.progress();
        threshold = Math.max(1, payload.threshold());
        visible = payload.visible();
    }

    private static void render(GuiGraphics graphics, net.minecraft.client.DeltaTracker deltaTracker) {
        if (!visible || progress <= 0) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) {
            return;
        }

        int screenW = graphics.guiWidth();
        int barW = 220;
        int barH = 10;
        int x = (screenW - barW) / 2;
        int y = 32;

        // 标题
        String title = "摄魂进度";
        int titleW = mc.font.width(title);
        graphics.drawString(mc.font, title, x + (barW - titleW) / 2, y - 11, SOUL_CYAN, true);

        // 外框 + 槽底
        graphics.fill(x - 2, y - 2, x + barW + 2, y + barH + 2, FRAME_DARK);
        graphics.fill(x - 1, y - 1, x + barW + 1, y + barH + 1, SOUL_CYAN_DIM);
        graphics.fill(x, y, x + barW, y + barH, TRACK_BG);

        // 填充
        int filled = (int) ((long) barW * progress / threshold);
        if (filled > 0) {
            graphics.fill(x, y, x + filled, y + barH, SOUL_CYAN);
            // 顶部一行亮边，让条子有体积感
            graphics.fill(x, y, x + filled, y + 2, 0xFFFFFFFF);
        }

        // 数值
        String count = progress + " / " + threshold;
        int countW = mc.font.width(count);
        graphics.drawString(mc.font, count, x + (barW - countW) / 2, y + barH + 4, 0xFFCFEFF7, true);
    }
}
