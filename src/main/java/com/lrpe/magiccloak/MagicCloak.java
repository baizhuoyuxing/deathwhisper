package com.lrpe.magiccloak;

import com.lrpe.magiccloak.attachment.ModAttachments;
import com.lrpe.magiccloak.event.CloakEffectHandler;
import com.lrpe.magiccloak.event.CloakParticleHandler;
import com.lrpe.magiccloak.event.OutpostLootHandler;
import com.lrpe.magiccloak.integration.CuriosIntegration;
import com.lrpe.magiccloak.recipe.ModRecipeSerializers;
import com.lrpe.magiccloak.registry.ModBlockEntities;
import com.lrpe.magiccloak.registry.ModBlocks;
import com.lrpe.magiccloak.registry.ModCreativeTabs;
import com.lrpe.magiccloak.registry.ModDataComponents;
import com.lrpe.magiccloak.registry.ModItems;
import com.lrpe.magiccloak.proto.ProtoItems;
import com.lrpe.magiccloak.registry.ModMenuTypes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.common.NeoForge;

/**
 * 魔法披风模组入口。
 * 注册数据组件、物品、配方、附件、专属创造标签页，并在游戏总线上统一处理
 * 胸甲槽 / Curios 背部槽的披风增益。Curios 为可选依赖，缺失时仅使用原版胸甲槽。
 */
@Mod(MagicCloak.MODID)
public class MagicCloak {
    public static final String MODID = "magiccloak";

    public MagicCloak(IEventBus modEventBus) {
        // 数据组件先于物品注册
        ModDataComponents.COMPONENTS.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);
        ProtoItems.ITEMS.register(modEventBus);
        ModBlocks.BLOCKS.register(modEventBus);
        ModBlocks.BLOCK_ITEMS.register(modEventBus);
        ModBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ModMenuTypes.MENUS.register(modEventBus);
        ModRecipeSerializers.SERIALIZERS.register(modEventBus);
        ModAttachments.ATTACHMENTS.register(modEventBus);
        ModCreativeTabs.TABS.register(modEventBus);

        // 物品能力（Curios 仅在加载时注册）
        modEventBus.addListener(this::registerCapabilities);

        // 游戏总线：统一披风增益（胸甲槽 + Curios 背槽）
        NeoForge.EVENT_BUS.addListener(CloakEffectHandler::onEntityTick);
        // 游戏总线：穿戴光环与手持动态粒子
        NeoForge.EVENT_BUS.addListener(CloakParticleHandler::onEntityTick);
        // 游戏总线：向前哨站箱子注入灵核心战利品
        NeoForge.EVENT_BUS.addListener(OutpostLootHandler::onLootTableLoad);
    }

    private void registerCapabilities(RegisterCapabilitiesEvent event) {
        if (ModList.get().isLoaded("curios")) {
            CuriosIntegration.registerCapabilities(event);
        }
    }
}
