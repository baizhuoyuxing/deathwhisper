package com.lrpe.magiccloak.client;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.component.CloakBuff;
import com.lrpe.magiccloak.integration.CuriosIntegration;
import com.lrpe.magiccloak.item.CloakModels;
import com.lrpe.magiccloak.registry.ModDataComponents;
import com.lrpe.magiccloak.registry.ModItems;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.neoforged.fml.ModList;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;

/**
 * 在穿戴者身上渲染魔法斗篷的实体渲染层。
 *
 * <p>同时覆盖原版胸甲槽与 Curios 背部槽（Curios 可选）。定制披风用预烘焙的
 * 彩色实体纹理；通用披风用灰度实体纹理 + 顶点 tint 动态染色，保留明暗立体感。
 */
public class CloakWearLayer<T extends LivingEntity, M extends EntityModel<T>>
        extends net.minecraft.client.renderer.entity.layers.RenderLayer<T, M> {
    /** 通用披风的灰度实体纹理（通过顶点颜色染色）。 */
    private static final ResourceLocation GENERIC_TEXTURE =
            ResourceLocation.fromNamespaceAndPath(MagicCloak.MODID,
                    "textures/entity/generic_magic_cloak.png");

    private final ModelPart cloak;

    public CloakWearLayer(RenderLayerParent<T, M> parent, EntityModelSet modelSet) {
        super(parent);
        ModelPart root = modelSet.bakeLayer(CloakWearModel.CLOAK_LAYER);
        this.cloak = CloakWearModel.cloakPart(root);
    }

    @Override
    public void render(
            PoseStack poseStack,
            MultiBufferSource buffer,
            int packedLight,
            T entity,
            float limbSwing,
            float limbSwingAmount,
            float partialTick,
            float ageInTicks,
            float netHeadYaw,
            float headPitch
    ) {
        if (entity.isInvisible()) {
            return;
        }
        ItemStack stack = findCloak(entity);
        if (stack == null || stack.isEmpty()) {
            return;
        }

        boolean generic = stack.is(ModItems.GENERIC_MAGIC_CLOAK.get());
        ResourceLocation texture;
        int tint = 0xFFFFFFFF;
        if (generic) {
            texture = GENERIC_TEXTURE;
            CloakBuff buff = stack.get(ModDataComponents.CLOAK_BUFF.get());
            if (buff != null) {
                int rgb = CloakModels.getDynamicColor(buff.effect(), buff.level());
                tint = 0xFF000000 | rgb;
            }
        } else {
            texture = CloakWearTextures.forCloak(stack);
        }
        if (texture == null) {
            return;
        }

        VertexConsumer consumer = buffer.getBuffer(RenderType.entityCutoutNoCull(texture));

        poseStack.pushPose();
        poseStack.translate(0.0F, 0.0F, 0.125F);
        float xRot = computeXRot(entity, partialTick);
        float zRot = computeZRot(entity);
        poseStack.mulPose(Axis.XP.rotationDegrees(xRot));
        poseStack.mulPose(Axis.ZP.rotationDegrees(zRot));
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0F - zRot / 2.0F));
        if (generic) {
            this.cloak.render(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY, tint);
        } else {
            this.cloak.render(poseStack, consumer, packedLight, OverlayTexture.NO_OVERLAY);
        }
        poseStack.popPose();
    }

    /**
     * 查找穿戴中的披风：优先原版胸甲槽，其次 Curios 背部槽；无则返回 null。
     */
    private ItemStack findCloak(T entity) {
        ItemStack chest = entity.getItemBySlot(EquipmentSlot.CHEST);
        if (isCloak(chest)) {
            return chest;
        }
        if (!ModList.get().isLoaded("curios")) {
            return null;
        }
        ItemStack[] found = {null};
        CuriosIntegration.forEachBackStack(entity, candidate -> {
            if (found[0] == null && isCloak(candidate)) {
                found[0] = candidate;
            }
        });
        return found[0];
    }

    private boolean isCloak(ItemStack stack) {
        return stack != null && !stack.isEmpty()
                && (stack.is(ModItems.MAGIC_CLOAK.get())
                || stack.is(ModItems.GENERIC_MAGIC_CLOAK.get()));
    }

    /**
     * 计算披风 X 轴旋转（前后摆动）。
     * 玩家用 xCloak 惯性；其他生物用行走摆动。
     */
    private float computeXRot(LivingEntity entity, float partialTick) {
        float angle = 6.0F;
        if (entity instanceof net.minecraft.world.entity.player.Player player) {
            double dx = Mth.lerp(partialTick, player.xCloakO, player.xCloak)
                    - Mth.lerp(partialTick, player.xo, player.getX());
            double dy = Mth.lerp(partialTick, player.yCloakO, player.yCloak)
                    - Mth.lerp(partialTick, player.yo, player.getY());
            double dz = Mth.lerp(partialTick, player.zCloakO, player.zCloak)
                    - Mth.lerp(partialTick, player.zo, player.getZ());
            float body = Mth.rotLerp(partialTick, entity.yBodyRotO, entity.yBodyRot);
            double sin = Mth.sin(body * (float) (Math.PI / 180.0));
            double cos = -Mth.cos(body * (float) (Math.PI / 180.0));
            float vertical = (float) dy * 10.0F;
            vertical = Mth.clamp(vertical, -6.0F, 32.0F);
            float back = (float) (dx * sin + dz * cos) * 100.0F;
            back = Mth.clamp(back, 0.0F, 150.0F);
            float bob = Mth.lerp(partialTick, player.oBob, player.bob);
            vertical += Mth.sin(Mth.lerp(partialTick, entity.walkDistO, entity.walkDist) * 6.0F)
                    * 32.0F * bob;
            angle = 6.0F + back / 2.0F + vertical;
        } else {
            float walk = Mth.lerp(partialTick, entity.walkDistO, entity.walkDist);
            angle += Mth.sin(walk * 6.0F) * 4.0F
                    * Mth.clamp(entity.walkAnimation.speed(partialTick), 0.0F, 1.0F);
        }
        if (entity.isCrouching()) {
            angle += 25.0F;
        }
        return angle;
    }

    /**
     * 计算披风 Z 轴旋转（左右倾斜），基于侧向速度，限制在小范围。
     */
    private float computeZRot(LivingEntity entity) {
        double side = entity.getDeltaMovement().z;
        return Mth.clamp((float) side * 8.0F, -10.0F, 10.0F);
    }
}
