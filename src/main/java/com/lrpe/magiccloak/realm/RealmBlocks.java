package com.lrpe.magiccloak.realm;

import com.lrpe.magiccloak.MagicCloak;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 亡灵领域相关方块注册（悲怨沙），同时注册对应 BlockItem。
 */
public class RealmBlocks {
    public static final DeferredRegister.Blocks BLOCKS =
            DeferredRegister.createBlocks(MagicCloak.MODID);
    public static final DeferredRegister.Items BLOCK_ITEMS =
            DeferredRegister.createItems(MagicCloak.MODID);

    public static final DeferredBlock<SorrowSandBlock> SORROW_SAND =
            BLOCKS.registerBlock("sorrow_sand", SorrowSandBlock::new,
                    BlockBehaviour.Properties.of()
                            .mapColor(MapColor.COLOR_CYAN)
                            // 与普通沙子一致：徒手可挖、脆弱
                            .strength(0.5F)
                            .sound(SoundType.SAND));

    public static final DeferredItem<BlockItem> SORROW_SAND_ITEM =
            BLOCK_ITEMS.registerSimpleBlockItem("sorrow_sand", SORROW_SAND);
}
