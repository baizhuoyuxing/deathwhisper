package com.lrpe.deathwhisper.realm;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 魂匣方块实体：只负责服务端环境粒子（一缕缕向上飘的魂火），
 * 不存任何数据——魂匣是否存在本身就是法师复活判定的全部依据。
 */
public class SoulPhylacteryBlockEntity extends BlockEntity {

    public SoulPhylacteryBlockEntity(BlockPos pos, BlockState state) {
        super(RealmBlockEntities.SOUL_PHYLACTERY.get(), pos, state);
    }

    /** 每 4 tick 在匣顶随机位置放一粒上升的魂火。 */
    public static void serverTick(ServerLevel level, BlockPos pos) {
        if (level.getGameTime() % 4L != 0L) {
            return;
        }
        double x = pos.getX() + 0.25 + level.getRandom().nextDouble() * 0.5;
        double y = pos.getY() + 0.95;
        double z = pos.getZ() + 0.25 + level.getRandom().nextDouble() * 0.5;
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, x, y, z,
                1, 0.0, 0.02, 0.0, 0.005);
    }
}
