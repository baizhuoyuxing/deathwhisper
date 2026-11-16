package com.lrpe.magiccloak.block;

import com.lrpe.magiccloak.block.entity.InfuserBlockEntity;
import com.lrpe.magiccloak.recipe.BuffDefinitions;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import com.mojang.serialization.MapCodec;
import org.jetbrains.annotations.Nullable;

/**
 * 魔法灌注台：披风唯一合成处，外形为原版炼药锅魔改。
 *
 * <p>潜行并手持药水右键：把药水第一个效果灌入锅内（消耗药水、返还空瓶），
 * 锅内液面显示该药水颜色；普通右键（或手持非药水）：打开灌注台合成界面。
 */
public class InfuserBlock extends BaseEntityBlock {
    public static final MapCodec<InfuserBlock> CODEC = simpleCodec(InfuserBlock::new);

    public InfuserBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new InfuserBlockEntity(pos, state);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level,
                                              BlockPos pos, Player player, InteractionHand hand,
                                              BlockHitResult hitResult) {
        if (!player.isCrouching()) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        // 先匹配白名单效果，再兼容任意模组有益效果
        Holder<MobEffect> effect = BuffDefinitions.extractBuff(stack);
        if (effect == null) {
            effect = BuffDefinitions.extractBeneficial(stack);
        }
        if (effect == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (level.getBlockEntity(pos) instanceof InfuserBlockEntity infuser) {
            var effectId = net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT
                    .getKey(effect.value());
            if (!level.isClientSide) {
                infuser.setInfusedEffect(effectId);
                if (!player.getAbilities().instabuild) {
                    stack.shrink(1);
                    giveGlassBottle(player);
                }
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide);
        }
        return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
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

    private static void giveGlassBottle(Player player) {
        ItemStack bottle = new ItemStack(Items.GLASS_BOTTLE);
        if (!player.getInventory().add(bottle)) {
            player.drop(bottle, false);
        }
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos,
                            BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock())) {
            if (level.getBlockEntity(pos) instanceof InfuserBlockEntity infuser) {
                net.minecraft.world.Containers.dropContents(level, pos, infuser);
            }
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }
}
