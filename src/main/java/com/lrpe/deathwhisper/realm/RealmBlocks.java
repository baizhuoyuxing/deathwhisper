package com.lrpe.deathwhisper.realm;

import com.lrpe.deathwhisper.Deathwhisper;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.PushReaction;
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

    /**
     * 魂匣：亡灵法师的命魂容器，金属质地。
     *
     * <p>硬度 -1（不可破坏、不可推动、免疫爆炸）：镐挖、炸药、活塞、凋零都拿它没办法，
     * 唯一入口是手持诛王剑右键（见 {@link SoulPhylacteryBlock}）。
     */
    public static final DeferredBlock<SoulPhylacteryBlock> SOUL_PHYLACTERY =
            BLOCKS.registerBlock("soul_phylactery", SoulPhylacteryBlock::new,
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_PURPLE)
                            .strength(-1.0F, 3600000.0F)
                            .sound(SoundType.METAL)
                            .pushReaction(PushReaction.BLOCK)
                            .requiresCorrectToolForDrops());

    public static final DeferredItem<BlockItem> SOUL_PHYLACTERY_ITEM =
            BLOCK_ITEMS.registerSimpleBlockItem("soul_phylactery", SOUL_PHYLACTERY);
}
