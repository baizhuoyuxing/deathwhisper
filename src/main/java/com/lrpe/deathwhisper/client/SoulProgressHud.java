package com.lrpe.deathwhisper.client;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.invasion.SoulInvasionState;
import com.lrpe.deathwhisper.network.SoulProgressPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;

/**
 * 摄魂进度 HUD：贴在物品栏左侧的一根细长小条，展示亡灵傀儡已摄取的魂魄比例。
 *
 * <p>只在收集期且进度大于 0 时出现，进出都做了淡入淡出，不会在屏幕上"啪"地跳出来；
 * 数值由服务端每秒推送的 {@link SoulProgressPayload} 更新。
 * 摄魂条填满时保持满格定格，与首领登场大字一起消失，之后不再出现。
 * 画在任何原版 HUD 之上（{@code registerAboveAll}），F3 或隐藏 HUD 时不画。
 */
@EventBusSubscriber(modid = Deathwhisper.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class SoulProgressHud {

    private static final ResourceLocation LAYER_ID =
            ResourceLocation.fromNamespaceAndPath(Deathwhisper.MODID, "soul_progress");

    /** 魂火主色，与 buff 图标一致。 */
    private static final int SOUL_CYAN = 0xFF3FE6FF;
    private static final int SOUL_CYAN_HILIGHT = 0xFFBFF6FF;
    private static final int FRAME_DARK = 0xCC000000;
    private static final int TRACK_BG = 0xFF101820;

    /** 原版物品栏尺寸，用来把条子贴到它左边。 */
    private static final int HOTBAR_WIDTH = 182;
    private static final int HOTBAR_HEIGHT = 22;
    /** 条子本体尺寸：4 宽、20 高，与物品栏同高但窄得多。 */
    private static final int BAR_WIDTH = 4;
    private static final int BAR_HEIGHT = 20;
    /** 条子与物品栏之间的间隙。 */
    private static final int BAR_GAP = 3;

    private static int progress = 0;
    private static int threshold = SoulInvasionState.INVASION_THRESHOLD;
    private static boolean visible = false;
    /** 当前不透明度，用于淡入淡出。 */
    private static float alpha = 0.0F;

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
        boolean show = holding || (visible && progress > 0);

        // 淡入淡出：每帧向目标值靠近一点，避免条子突兀地跳出/消失
        float goal = show ? 1.0F : 0.0F;
        alpha += (goal - alpha) * 0.18F;
        if (!show && alpha < 0.02F) {
            alpha = 0.0F;
            return;
        }

        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.getDebugOverlay().showDebugScreen()) {
            return;
        }

        int screenW = graphics.guiWidth();
        int screenH = graphics.guiHeight();
        int hotbarLeft = (screenW - HOTBAR_WIDTH) / 2;
        int hotbarTop = screenH - HOTBAR_HEIGHT;

        int x = hotbarLeft - BAR_GAP - BAR_WIDTH;
        int y = hotbarTop + (HOTBAR_HEIGHT - BAR_HEIGHT) / 2;

        // 外框 + 槽底
        graphics.fill(x - 1, y - 1, x + BAR_WIDTH + 1, y + BAR_HEIGHT + 1, scaleAlpha(FRAME_DARK, alpha));
        graphics.fill(x, y, x + BAR_WIDTH, y + BAR_HEIGHT, scaleAlpha(TRACK_BG, alpha));

        // 自下而上填充：越满，青色柱越高
        int filled = (int) ((long) BAR_HEIGHT * progress / threshold);
        if (progress > 0 && filled == 0) {
            filled = 1;
        }
        if (filled > 0) {
            int top = y + BAR_HEIGHT - filled;
            graphics.fill(x, top, x + BAR_WIDTH, y + BAR_HEIGHT, scaleAlpha(SOUL_CYAN, alpha));
            // 左侧一列高光，让细条在深色场景里也能看清
            graphics.fill(x, top, x + 1, y + BAR_HEIGHT, scaleAlpha(SOUL_CYAN_HILIGHT, alpha));
        }
    }

    /** 按淡入淡出进度整体压低不透明度。 */
    private static int scaleAlpha(int color, float factor) {
        int a = (int) (((color >>> 24) & 0xFF) * factor);
        return (a << 24) | (color & 0x00FFFFFF);
    }
}
