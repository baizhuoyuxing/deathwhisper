package com.lrpe.deathwhisper.realm;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 悲怨沙：亡灵领域的标志性方块。
 *
 * <p>纹理与普通沙子一致但呈青白色；作为普通固体方块，{@code 不具备沙子的重力}（不会下落）。
 * 仅玩家踩在上面时会被持续施加「减速 I」，维度内其他生物不受影响；离开后效果在短时间内消退。
 */
public class SorrowSandBlock extends Block {
    public static final MapCodec<SorrowSandBlock> CODEC = simpleCodec(SorrowSandBlock::new);

    /** 减速持续 2 秒（40 tick），stepOn 每 tick 刷新，离开后约 2 秒恢复。 */
    private static final int SLOWNESS_DURATION_TICKS = 40;
    /** amplifier 0 = 减速 I。 */
    private static final int SLOWNESS_AMPLIFIER = 0;

    public SorrowSandBlock(Properties properties) {
        super(properties);
    }

    @Override
    public MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    public void stepOn(Level level, BlockPos pos, BlockState state, Entity entity) {
        // 仅对玩家生效；维度内其他生物（亡灵怪物等）不受减速影响。
        if (!level.isClientSide && entity instanceof Player player) {
            player.addEffect(new MobEffectInstance(
                    MobEffects.MOVEMENT_SLOWDOWN,
                    SLOWNESS_DURATION_TICKS,
                    SLOWNESS_AMPLIFIER));
        }
        super.stepOn(level, pos, state, entity);
    }
}
