package com.lrpe.magiccloak.registry;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.block.InfuserBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 方块注册：魔法灌注台（披风唯一合成处）。
 * 同时注册方块对应的 BlockItem，使其出现在创造标签与物品栏。
 */
public class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(MagicCloak.MODID);
    public static final DeferredRegister.Items BLOCK_ITEMS =
            DeferredRegister.createItems(MagicCloak.MODID);

    public static final DeferredBlock<InfuserBlock> INFUSER =
            BLOCKS.registerBlock("infuser", InfuserBlock::new,
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(4.0F, 8.0F)
                            .requiresCorrectToolForDrops()
                            .sound(SoundType.METAL));

    public static final DeferredItem<BlockItem> INFUSER_ITEM =
            BLOCK_ITEMS.registerSimpleBlockItem("infuser", INFUSER);
}
