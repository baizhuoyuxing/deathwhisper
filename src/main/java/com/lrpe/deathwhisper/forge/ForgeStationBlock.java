package com.lrpe.deathwhisper.forge;

import com.lrpe.deathwhisper.forge.entity.ForgeStationBlockEntity;
import com.mojang.serialization.MapCodec;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * 铸剑工艺站：四凝之剑的唯一铸造处，玩家在此放入风林火山四核心铸剑。
 *
 * <p>右键打开工艺站界面；方块被破坏时掉落内部所有物品。
 */
public class ForgeStationBlock extends BaseEntityBlock {
    public static final MapCodec<ForgeStationBlock> CODEC = simpleCodec(ForgeStationBlock::new);

    public ForgeStationBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new ForgeStationBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                               Player player, BlockHitResult hitResult) {
        if (level.isClientSide) {
            return InteractionResult.SUCCESS;
        }
        player.openMenu(state.getMenuProvider(level, pos));
        return InteractionResult.CONSUME;
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos,
                            BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof ForgeStationBlockEntity station) {
                net.minecraft.world.Containers.dropContents(level, pos, station);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
