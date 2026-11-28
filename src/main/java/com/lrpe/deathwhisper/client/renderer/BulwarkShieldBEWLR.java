package com.lrpe.deathwhisper.client.renderer;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.gear.BlackguardBulwarkItem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.ShieldModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** 使用原版盾牌几何，仅替换为黑铠盾面贴图。 */
public class BulwarkShieldBEWLR extends BlockEntityWithoutLevelRenderer {

    public static final ResourceLocation TEXTURE =
            ResourceLocation.fromNamespaceAndPath(Deathwhisper.MODID, "textures/entity/blackguard_bulwark_shield.png");

    private final ShieldModel model;

    public BulwarkShieldBEWLR(BlockEntityRenderDispatcher dispatcher, EntityModelSet models) {
        super(dispatcher, models);
        this.model = new ShieldModel(models.bakeLayer(ModelLayers.SHIELD));
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext context, PoseStack poseStack,
                             MultiBufferSource buffer, int packedLight, int packedOverlay) {
        if (!(stack.getItem() instanceof BlackguardBulwarkItem)) {
            super.renderByItem(stack, context, poseStack, buffer, packedLight, packedOverlay);
            return;
        }

        poseStack.pushPose();
        poseStack.scale(1.0F, -1.0F, -1.0F);
        VertexConsumer consumer = ItemRenderer.getFoilBufferDirect(
                buffer, RenderType.entityCutoutNoCull(TEXTURE), true, stack.hasFoil());
        this.model.handle().render(poseStack, consumer, packedLight, packedOverlay);
        this.model.plate().render(poseStack, consumer, packedLight, packedOverlay);
        poseStack.popPose();
    }
}
