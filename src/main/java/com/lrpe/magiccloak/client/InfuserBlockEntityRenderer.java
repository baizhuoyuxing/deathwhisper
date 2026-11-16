package com.lrpe.magiccloak.client;

import com.lrpe.magiccloak.block.entity.InfuserBlockEntity;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import org.joml.Matrix4f;

/**
 * 灌注台液面渲染器：当方块实体记录了灌入的药水效果时，在锅内 y=12 处
 * 渲染一个只朝上的半透明平面，颜色取该药水效果的颜色。
 */
public class InfuserBlockEntityRenderer implements BlockEntityRenderer<InfuserBlockEntity> {

    private static final float MIN_X = 2.0F / 16.0F;
    private static final float MAX_X = 14.0F / 16.0F;
    private static final float MIN_Z = 2.0F / 16.0F;
    private static final float MAX_Z = 14.0F / 16.0F;
    private static final float SURFACE_Y = 12.0F / 16.0F;
    private static final int ALPHA = 220;

    public InfuserBlockEntityRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(InfuserBlockEntity blockEntity, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight, int packedOverlay) {
        Holder<MobEffect> holder = blockEntity.getInfusedEffect();
        if (holder == null) {
            return;
        }
        int color = holder.value().getColor();
        int red = (color >> 16) & 0xFF;
        int green = (color >> 8) & 0xFF;
        int blue = color & 0xFF;

        poseStack.pushPose();
        Matrix4f matrix = poseStack.last().pose();

        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.begin(
                VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_COLOR);
        buffer.addVertex(matrix, MIN_X, SURFACE_Y, MIN_Z).setColor(red, green, blue, ALPHA);
        buffer.addVertex(matrix, MIN_X, SURFACE_Y, MAX_Z).setColor(red, green, blue, ALPHA);
        buffer.addVertex(matrix, MAX_X, SURFACE_Y, MAX_Z).setColor(red, green, blue, ALPHA);
        buffer.addVertex(matrix, MAX_X, SURFACE_Y, MIN_Z).setColor(red, green, blue, ALPHA);
        BufferUploader.drawWithShader(buffer.buildOrThrow());

        RenderSystem.disableBlend();
        poseStack.popPose();
    }
}
