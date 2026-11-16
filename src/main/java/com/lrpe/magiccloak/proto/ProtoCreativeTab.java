package com.lrpe.magiccloak.proto;

import com.lrpe.magiccloak.MagicCloak;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 阶段 0 验证用创造标签：仅提供测试书，验证通过后可移除。
 */
public class ProtoCreativeTab {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MagicCloak.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> PROTO_TAB =
            TABS.register("proto_tab", () -> CreativeModeTab.builder()
                    .title(Component.literal("亡语 · 阶段0验证"))
                    .icon(ForbiddenBookProto::createBook)
                    .displayItems((parameters, output) -> {
                        output.accept(ForbiddenBookProto.createBook());
                        output.accept(new ItemStack(ProtoItems.DATA_TESTER.get()));
                        output.accept(new ItemStack(ProtoItems.DIMENSION_TESTER.get()));
                        output.accept(new ItemStack(ProtoItems.SLAYER_SWORD.get()));
                        output.accept(new ItemStack(ProtoItems.IMMUNE_BOSS_EGG.get()));
                    })
                    .build());
}
