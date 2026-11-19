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
 * 摄魂条填满时保持满格定格，与首领登场大字一起消失，之后不再出现。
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

    /**
     * 是否处于「满条定格」状态。
     *
     * <p>摄魂条填满的瞬间服务端会停推可见标记（阶段已进入侵期），但玩家此时还要看两秒的
     * 首领登场大字；这两秒内把条子锁在满格，与大字一同消失，避免条先消失、字后消失的割裂。
     */
    private static boolean holding = false;

    private SoulProgressHud() {
    }

    /** 定格在满格，供首领登场横幅期间显示。 */
    static void holdBar() {
        progress = threshold;
        visible = true;
        holding = true;
    }

    /** 解除定格并彻底收起进度条（入侵期不再需要）。 */
    static void releaseBar() {
        holding = false;
        visible = false;
        progress = 0;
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
        if (!holding && (!visible || progress <= 0)) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) {
            return;
        }

        int screenW = graphics.guiWidth();
        int barW = 150;
        int barH = 6;
        int x = (screenW - barW) / 2;
        int y = 26;

        // 标题
        String title = "摄魂";
        int titleW = mc.font.width(title);
        graphics.drawString(mc.font, title, x + (barW - titleW) / 2, y - 10, SOUL_CYAN, true);

        // 外框 + 槽底
        graphics.fill(x - 1, y - 1, x + barW + 1, y + barH + 1, FRAME_DARK);
        graphics.fill(x, y, x + barW, y + barH, TRACK_BG);

        // 填充
        int filled = (int) ((long) barW * progress / threshold);
        if (filled > 0) {
            graphics.fill(x, y, x + filled, y + barH, SOUL_CYAN);
            // 顶部一行亮边，让条子有体积感
            graphics.fill(x, y, x + filled, y + 1, 0xFFFFFFFF);
        }

        // 数值
        String count = progress + " / " + threshold;
        int countW = mc.font.width(count);
        graphics.drawString(mc.font, count, x + (barW - countW) / 2, y + barH + 3, 0xFFCFEFF7, true);
    }
}
