package com.lrpe.deathwhisper.proto;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.forge.registry.ForgeStationBlocks;
import com.lrpe.deathwhisper.realm.RealmBlocks;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 模组创造标签：阶段 0/1 验证物品与阶段 2 亡灵傀儡、小传送门。
 */
public class ProtoCreativeTab {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, Deathwhisper.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> PROTO_TAB =
            TABS.register("proto_tab", () -> CreativeModeTab.builder()
                    .title(Component.literal("亡语 · 死寂荒原"))
                    .icon(ForbiddenBookProto::createBook)
                    .displayItems((parameters, output) -> {
                        output.accept(ForbiddenBookProto.createBook());
                        output.accept(new ItemStack(ProtoItems.NECROMANCER_EGG.get()));
                        output.accept(new ItemStack(ProtoItems.UNDEAD_PUPPET_EGG.get()));
                        output.accept(new ItemStack(ProtoItems.WRAITH_ARCHER_EGG.get()));
                        output.accept(new ItemStack(ProtoItems.BLACKGUARD_TITAN_EGG.get()));
                        output.accept(new ItemStack(ProtoItems.SKELETAL_PTEROSAUR_EGG.get()));
                        output.accept(new ItemStack(ProtoItems.WIND_CORE.get()));
                        output.accept(new ItemStack(ProtoItems.FOREST_CORE.get()));
                        output.accept(new ItemStack(ProtoItems.FIRE_CORE.get()));
                        output.accept(new ItemStack(ProtoItems.MOUNTAIN_CORE.get()));
                        output.accept(new ItemStack(ProtoItems.BROKEN_HILT.get()));
                        output.accept(new ItemStack(ProtoItems.QUAD_SWORD.get()));
                        output.accept(new ItemStack(ProtoItems.KING_SLAYER_SWORD.get()));
                        output.accept(new ItemStack(ProtoItems.SOUL_FLAME.get()));
                        output.accept(new ItemStack(ProtoItems.SOUL_FIRE_ARROW.get()));
                        output.accept(new ItemStack(ProtoItems.PTEROSAUR_BONE.get()));
                        output.accept(new ItemStack(ProtoItems.SHARPENED_BONE.get()));
                        output.accept(new ItemStack(ProtoItems.SKY_RIPPER_CLAW.get()));
                        output.accept(new ItemStack(ProtoItems.BLACKGUARD_FRAGMENT.get()));
                        output.accept(new ItemStack(ProtoItems.RIVETED_BLACK_PLATE.get()));
                        output.accept(new ItemStack(ProtoItems.BLACKGUARD_BULWARK.get()));
                        output.accept(new ItemStack(ForgeStationBlocks.FORGE_STATION_ITEM.get()));
                        output.accept(new ItemStack(RealmBlocks.SORROW_SAND_ITEM.get()));
                        output.accept(new ItemStack(RealmBlocks.SOUL_PHYLACTERY_ITEM.get()));
                    })
                    .build());
}

