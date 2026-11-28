package com.lrpe.deathwhisper.client;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.forge.ForgeStationMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;

/**
 * 铸剑工艺站屏幕：2 倍分辨率背景图（352×368 映射到 176×184），
 * 自绘金色标题与浅色背包标签，并在可铸剑时给成品槽加一圈呼吸魂光。
 */
public class ForgeStationScreen extends AbstractContainerScreen<ForgeStationMenu> {
    private static final ResourceLocation BG =
            ResourceLocation.fromNamespaceAndPath(Deathwhisper.MODID, "textures/gui/forge_station_gui.png");

    /** 背景图实际像素尺寸，与 imageWidth/imageHeight 成 2 倍关系。 */
    private static final int TEX_W = 352;
    private static final int TEX_H = 368;

    private static final int TITLE_COLOR = 0xFFE2C069;
    private static final int LABEL_COLOR = 0xFF9A93AB;

    public ForgeStationScreen(ForgeStationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 184;
        // 背包标签压在分隔线（y=106）之上，不碰第一排背包槽
        this.inventoryLabelY = 100;
        this.titleLabelX = 12;
        this.titleLabelY = 4;
    }

    @Override
    public void render(GuiGraphics guiGraphics, int mouseX, int mouseY, float partialTick) {
        super.render(guiGraphics, mouseX, mouseY, partialTick);
        this.renderTooltip(guiGraphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics guiGraphics, float partialTick, int mouseX, int mouseY) {
        int left = (this.width - this.imageWidth) / 2;
        int top = (this.height - this.imageHeight) / 2;
        // 关键：要用「目标尺寸 + 源尺寸」分离的那个重载。
        // 若只传 imageWidth/imageHeight 当源尺寸，UV 会按 352 归一化，只取到纹理左上 1/4 再放大——
        // 表现就是法阵和槽位整体放大一倍、向右下偏移。
        guiGraphics.blit(BG, left, top, this.imageWidth, this.imageHeight,
                0.0F, 0.0F, TEX_W, TEX_H, TEX_W, TEX_H);

        // 材料齐全时成品槽外的魂光呼吸
        ItemStack result = this.menu.getSlot(ForgeStationMenu.SLOT_RESULT).getItem();
        if (!result.isEmpty()) {
            float t = (System.currentTimeMillis() % 1600L) / 1600.0F;
            int alpha = (int) (70 + 90 * Mth.sin(t * (float) Math.PI * 2.0F));
            alpha = Mth.clamp(alpha, 0, 255);
            int argb = (alpha << 24) | 0x009DF2E6;
            int x = left + 78;
            int y = top + 82;
            guiGraphics.fill(x, y, x + 20, y + 1, argb);
            guiGraphics.fill(x, y + 19, x + 20, y + 20, argb);
            guiGraphics.fill(x, y, x + 1, y + 20, argb);
            guiGraphics.fill(x + 19, y, x + 20, y + 20, argb);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics guiGraphics, int mouseX, int mouseY) {
        // 默认标题是 0x404040 深灰，在暗色底板上几乎看不清，改成金色自绘
        guiGraphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, TITLE_COLOR, true);
        guiGraphics.drawString(this.font, this.playerInventoryTitle, this.inventoryLabelX, this.inventoryLabelY,
                LABEL_COLOR, false);
    }
}

