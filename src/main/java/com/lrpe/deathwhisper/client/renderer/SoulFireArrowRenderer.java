package com.lrpe.deathwhisper.client.renderer;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.gear.SoulFireArrow;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/**
 * 游魂箭的飞行体渲染：沿用原版箭的几何与 UV 布局，只把贴图换成青蓝版。
 *
 * <p>{@link ArrowRenderer} 是抽象类，必须自己提供 {@code getTextureLocation}，
 * 否则没法直接 {@code ArrowRenderer::new}。
 */
public class SoulFireArrowRenderer extends ArrowRenderer<SoulFireArrow> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            Deathwhisper.MODID, "textures/entity/projectiles/soul_fire_arrow.png");

    public SoulFireArrowRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(SoulFireArrow entity) {
        return TEXTURE;
    }
}
