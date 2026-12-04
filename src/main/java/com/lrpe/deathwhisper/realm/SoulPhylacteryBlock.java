package com.lrpe.deathwhisper.realm;

import com.lrpe.deathwhisper.gear.KingSlayerSword;
import com.mojang.serialization.MapCodec;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * 魂匣：亡灵法师寄存命魂的容器。
 *
 * <p>魂匣存在时，法师受到致命伤不会真正死亡，而是倒下后借魂重塑（见
 * {@link com.lrpe.deathwhisper.undead.Necromancer}）。
 *
 * <p><b>除诛王剑以外无法破坏</b>：方块硬度为 -1，镐挖、爆炸、活塞、凋零都不生效；
 * 唯一手段是手持 {@link KingSlayerSword} 右键斩碎，这也让「六息窗口」变成
 * 「杀掉他、拿到剑、再回头砸匣」的一条完整动作。
 */
public class SoulPhylacteryBlock extends BaseEntityBlock {

    public static final MapCodec<SoulPhylacteryBlock> CODEC = simpleCodec(SoulPhylacteryBlock::new);

    public SoulPhylacteryBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Nullable
    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new SoulPhylacteryBlockEntity(pos, state);
    }

    @Nullable
    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state,
                                                                  BlockEntityType<T> blockEntityType) {
        if (level.isClientSide) {
            return null;
        }
        return (lvl, pos, st, be) -> SoulPhylacteryBlockEntity.serverTick((ServerLevel) lvl, pos);
    }

    /** 手持诛王剑右键：直接斩碎魂匣（普通挖掘也可以，只是慢一些）。 */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos,
                                                Player player, BlockHitResult hitResult) {
        boolean kingBlade = player.getMainHandItem().getItem() instanceof KingSlayerSword
                || player.getOffhandItem().getItem() instanceof KingSlayerSword;
        if (!kingBlade) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            level.destroyBlock(pos, true, player);
            shatter((ServerLevel) level, pos);
            player.displayClientMessage(
                    Component.translatable("deathwhisper.phylactery.sealed")
                            .withStyle(ChatFormatting.DARK_RED), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    // 方块硬度为 -1，挖矿流程走不到破坏分支；
    // 唯一的破坏入口是上面的 useWithoutItem（持诛王剑右键），不另设 playerDestroy。

    /**
     * 在 Boss 附近确保存在一个魂匣：已有时直接返回其位置；否则在 Boss 身后或侧旁
     * 找一块实地，立一根磨制黑石砖祭台并把魂匣放在上面。
     *
     * <p>只在 Boss 首次 tick 调用一次；搜索半径覆盖整个王座厅，幂等不重复放置。
     */
    @Nullable
    public static BlockPos ensureNearby(ServerLevel level, BlockPos bossFeet, float bossYRot) {
        BlockPos existing = findVessel(level, bossFeet, 40);
        if (existing != null) {
            return existing;
        }

        // 候选水平偏移：优先身后，再两侧，最后四周环位
        Direction back = Direction.fromYRot(bossYRot).getOpposite();
        int[][] candidates = {
                {back.getStepX() * 5, back.getStepZ() * 5},
                {-back.getStepZ() * 5, back.getStepX() * 5},
                {back.getStepZ() * 5, -back.getStepX() * 5},
                {back.getStepX() * 7, back.getStepZ() * 7},
                {6, 0}, {-6, 0}, {0, 6}, {0, -6},
                {8, 4}, {-8, 4}, {8, -4}, {-8, -4}
        };

        for (int[] offset : candidates) {
            BlockPos pedestal = findPedestalSpot(level,
                    bossFeet.getX() + offset[0], bossFeet.getY(), bossFeet.getZ() + offset[1]);
            if (pedestal != null) {
                level.setBlock(pedestal, Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState(), 3);
                BlockPos vesselPos = pedestal.above();
                level.setBlock(vesselPos,
                        RealmBlocks.SOUL_PHYLACTERY.get().defaultBlockState(), 3);
                return vesselPos;
            }
        }
        return null;
    }

    /** 在给定柱位向下找实地，返回可放祭台的空气格（实地之上）；要求上方两格可替换。 */
    @Nullable
    private static BlockPos findPedestalSpot(ServerLevel level, int x, int bossY, int z) {
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos(x, bossY + 2, z);
        for (int dy = 0; dy < 8; dy++) {
            BlockPos ground = cursor.below(dy);
            if (ground.getY() < level.getMinBuildHeight() + 1) {
                return null;
            }
            BlockState groundState = level.getBlockState(ground);
            if (groundState.isSolidRender(level, ground)
                    && level.getBlockState(ground.above()).canBeReplaced()
                    && level.getBlockState(ground.above(2)).canBeReplaced()) {
                return ground.above();
            }
        }
        return null;
    }

    /** 半径内找最近的魂匣；找不到返回 null。 */
    @Nullable
    public static BlockPos findVessel(net.minecraft.world.level.Level level,
                                      BlockPos center, double radius) {
        int r = (int) radius;
        BlockPos best = null;
        double bestDist = radius * radius;
        for (BlockPos pos : BlockPos.betweenClosed(
                center.offset(-r, -10, -r), center.offset(r, 10, r))) {
            if (level.getBlockState(pos).is(RealmBlocks.SOUL_PHYLACTERY.get())) {
                double dist = pos.distSqr(center);
                if (dist < bestDist) {
                    bestDist = dist;
                    best = pos.immutable();
                }
            }
        }
        return best;
    }

    /** 魂匣破碎的粒子与音效。 */
    public static void shatter(ServerLevel level, BlockPos pos) {
        double x = pos.getX() + 0.5;
        double y = pos.getY() + 0.6;
        double z = pos.getZ() + 0.5;
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y, z, 40, 0.45, 0.55, 0.45, 0.06);
        level.sendParticles(ParticleTypes.SOUL, x, y + 0.2, z, 24, 0.35, 0.45, 0.35, 0.04);
        level.playSound(null, x, y, z, SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(),
                SoundSource.HOSTILE, 1.1F, 0.7F);
        level.playSound(null, x, y, z, SoundEvents.GLASS_BREAK,
                SoundSource.HOSTILE, 0.9F, 0.7F);
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context,
                                List<Component> tooltip, TooltipFlag flag) {
        Component desc = Component.translatable("block.deathwhisper.soul_phylactery.desc")
                .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC);
        if (!desc.getString().isBlank()) {
            tooltip.add(desc);
        }
        Component hint = Component.translatable("block.deathwhisper.soul_phylactery.hint")
                .withStyle(ChatFormatting.GRAY);
        if (!hint.getString().isBlank()) {
            tooltip.add(hint);
        }
    }
}
