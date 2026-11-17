package com.lrpe.magiccloak.client;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.forge.ForgeStationMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * 铸剑工艺站屏幕：使用自定义 GUI 背景图，标题与背包标签。
 */
public class ForgeStationScreen extends AbstractContainerScreen<ForgeStationMenu> {
    private static final ResourceLocation BG =
            ResourceLocation.fromNamespaceAndPath(MagicCloak.MODID, "textures/gui/forge_station_gui.png");

    public ForgeStationScreen(ForgeStationMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        this.imageWidth = 176;
        this.imageHeight = 184;
        this.inventoryLabelY = this.imageHeight - 92;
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
        // 必须传入纹理实际尺寸 176x184；7 参数重载默认按 256x256 采样会导致 UV 错位
        guiGraphics.blit(BG, left, top, 0.0F, 0.0F, this.imageWidth, this.imageHeight, 176, 184);
    }
}
