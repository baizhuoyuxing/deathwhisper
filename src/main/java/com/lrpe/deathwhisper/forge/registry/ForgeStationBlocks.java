package com.lrpe.deathwhisper.forge.registry;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.forge.ForgeStationBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 铸剑工艺站方块注册，同时注册对应 BlockItem。
 */
public class ForgeStationBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Deathwhisper.MODID);
    public static final DeferredRegister.Items BLOCK_ITEMS = DeferredRegister.createItems(Deathwhisper.MODID);

    public static final DeferredBlock<ForgeStationBlock> FORGE_STATION =
            BLOCKS.registerBlock("forge_station", ForgeStationBlock::new,
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.METAL)
                            .strength(4.0F, 8.0F)
                            .requiresCorrectToolForDrops()
                            .sound(SoundType.METAL));

    public static final DeferredItem<BlockItem> FORGE_STATION_ITEM =
            BLOCK_ITEMS.registerSimpleBlockItem("forge_station", FORGE_STATION);
}
