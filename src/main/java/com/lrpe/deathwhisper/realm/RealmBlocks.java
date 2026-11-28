package com.lrpe.deathwhisper.realm;

import com.lrpe.deathwhisper.Deathwhisper;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 亡灵领域相关方块注册（悲怨沙），同时注册对应 BlockItem。
 */
public class RealmBlocks {
    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(Deathwhisper.MODID);
    public static final DeferredRegister.Items BLOCK_ITEMS =
            DeferredRegister.createItems(Deathwhisper.MODID);

    public static final DeferredBlock<SorrowSandBlock> SORROW_SAND =
            BLOCKS.registerBlock("sorrow_sand", SorrowSandBlock::new,
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_CYAN)
                            // 与普通沙子一致：徒手可挖、脆弱
                            .strength(0.5F)
                            .sound(SoundType.SAND));

    public static final DeferredItem<BlockItem> SORROW_SAND_ITEM =
            BLOCK_ITEMS.registerSimpleBlockItem("sorrow_sand", SORROW_SAND);

    /** 魂匣：亡灵法师的命魂容器，金属质地、需要镐挖，防爆但可被玩家破坏。 */
    public static final DeferredBlock<SoulPhylacteryBlock> SOUL_PHYLACTERY =
            BLOCKS.registerBlock("soul_phylactery", SoulPhylacteryBlock::new,
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_PURPLE)
                            .strength(4.0F, 9.0F)
                            .sound(SoundType.METAL)
                            .requiresCorrectToolForDrops());

    public static final DeferredItem<BlockItem> SOUL_PHYLACTERY_ITEM =
            BLOCK_ITEMS.registerSimpleBlockItem("soul_phylactery", SOUL_PHYLACTERY);
}
