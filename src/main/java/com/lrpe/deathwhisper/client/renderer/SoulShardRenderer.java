package com.lrpe.deathwhisper.client.renderer;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.client.ModModelLayers;
import com.lrpe.deathwhisper.client.model.SoulShardModel;
import com.lrpe.deathwhisper.undead.SoulShard;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;

/**
 * 灵魂碎片渲染器：投掷物不是 Mob，直接继承 {@link EntityRenderer}，
 * 手动调用 {@link SoulShardModel} 的动画与渲染。
 */
public class SoulShardRenderer extends EntityRenderer<SoulShard> {

    private static final ResourceLocation TEXTURE = ResourceLocation.fromNamespaceAndPath(
            Deathwhisper.MODID, "textures/entity/soul_shard.png");

    private final SoulShardModel model;

    public SoulShardRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new SoulShardModel(context.bakeLayer(ModModelLayers.SOUL_SHARD));
    }

    @Override
    public void render(SoulShard entity, float entityYaw, float partialTicks, PoseStack poseStack,
                       MultiBufferSource buffer, int packedLight) {
        poseStack.pushPose();
        this.model.setupAnim(entity, 0.0F, 0.0F, entity.tickCount + partialTicks, 0.0F, 0.0F);
        VertexConsumer consumer = buffer.getBuffer(this.model.renderType(TEXTURE));
        this.model.renderToBuffer(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
        poseStack.popPose();
        super.render(entity, entityYaw, partialTicks, poseStack, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(SoulShard entity) {
        return TEXTURE;
    }
}
