package com.lrpe.deathwhisper.invasion;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.realm.RealmDimensions;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.level.ChunkEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 荒原上的石碑：进入/生成某个区块时，按区块坐标做一份确定性随机，决定这一块荒原上立不立碑。
 *
 * <p>为什么不用 worldgen 的 structure：石碑只有 1×3×1，做成 jigsaw 模板成本高、还得管
 * 生成表；这里直接按 {@link ChunkEvent.Load} 补一笔方块，位置由区块坐标哈希决定，
 * 所以同一个区块反复加载还是同一块地方，不会越刷越多。
 *
 * <p>视觉：黑石基座 + 两层雕刻黑石 + 半砖压顶，顶上坐一盏灵魂灯；塌掉的版本只剩
 * 半截碑身和裂开黑石，配合荒原的破败感。
 */
@EventBusSubscriber(modid = Deathwhisper.MODID)
public final class SteleDecorator {

    private static final Logger LOGGER = LoggerFactory.getLogger("deathwhisper/Stele");

    /** 每个区块立碑的概率。 */
    private static final float CHUNK_CHANCE = 0.26F;

    /** 判定「这一列已经有碑」用的基座方块。 */
    private static final BlockState BASE = Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();

    private SteleDecorator() {
    }

    @SubscribeEvent
    public static void onChunkLoad(ChunkEvent.Load event) {
        LevelAccessor accessor = event.getLevel();
        if (!(accessor instanceof ServerLevel realm)) {
            return;
        }
        if (!realm.dimension().equals(RealmDimensions.UNDEAD_REALM)) {
            return;
        }
        LevelChunk chunk = (LevelChunk) event.getChunk();
        RandomSource random = randomFor(chunk.getPos());
        if (random.nextFloat() > CHUNK_CHANCE) {
            return;
        }
        int x = (chunk.getPos().x << 4) + 3 + random.nextInt(10);
        int z = (chunk.getPos().z << 4) + 3 + random.nextInt(10);
        tryBuild(realm, x, z, random);
    }

    /** 区块坐标 → 固定种子：同一块地方永远是同一个结果。 */
    private static RandomSource randomFor(ChunkPos pos) {
        long seed = pos.x * 341873128712L + pos.z * 132897987541L + 0x5E57E1L;
        return RandomSource.create(seed);
    }

    /**
     * 在指定列上立一块碑（地面不合适则放弃）。
     *
     * @return {@code true} 表示真的立起来了
     */
    public static boolean tryBuild(ServerLevel realm, int x, int z, RandomSource random) {
        int y = realm.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        if (y <= realm.getMinBuildHeight() + 8) {
            return false;
        }
        BlockPos ground = new BlockPos(x, y - 1, z);
        if (!realm.getBlockState(ground).isSolidRender(realm, ground)) {
            return false;
        }
        // 头顶必须是露天的空地，别把碑塞进城堡或洞穴里
        if (realm.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) != y) {
            return false;
        }
        for (int dy = 0; dy < 4; dy++) {
            BlockState above = realm.getBlockState(new BlockPos(x, y + dy, z));
            if (!above.isAir()) {
                return false;
            }
        }
        // 已经有碑了（同一位置重复加载）就别再叠
        if (realm.getBlockState(new BlockPos(x, y, z)).is(BASE.getBlock())) {
            return false;
        }

        int variant = random.nextInt(3);
        place(realm, x, y, z, variant, random);
        return true;
    }

    /** 三种碑型：完整碑、断碑、带灯的小祭坛。 */
    private static void place(ServerLevel realm, int x, int y, int z, int variant, RandomSource random) {
        BlockState chiseled = Blocks.CHISELED_POLISHED_BLACKSTONE.defaultBlockState();
        BlockState cracked = Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        BlockState slab = Blocks.POLISHED_BLACKSTONE_SLAB.defaultBlockState();
        BlockState tiles = Blocks.DEEPSLATE_TILES.defaultBlockState();
        BlockState lantern = Blocks.SOUL_LANTERN.defaultBlockState();

        switch (variant) {
            case 0 -> {
                // 完整石碑：基座 + 两层碑身 + 压顶 + 灵魂灯
                set(realm, x, y, z, BASE);
                set(realm, x, y + 1, z, chiseled);
                set(realm, x, y + 2, z, chiseled);
                set(realm, x, y + 3, z, slab);
                set(realm, x, y + 4, z, lantern);
                // 两侧碎石，像被人挖开过
                set(realm, x - 1, y, z, cracked);
                set(realm, x + 1, y, z, random.nextBoolean() ? cracked : tiles);
            }
            case 1 -> {
                // 断碑：只剩半截，压顶歪着
                set(realm, x, y, z, BASE);
                set(realm, x, y + 1, z, chiseled);
                set(realm, x, y + 2, z, cracked);
                set(realm, x - 1, y, z, tiles);
            }
            default -> {
                // 小祭坛：3 格基台 + 中间一块矮碑 + 灯
                set(realm, x, y, z, BASE);
                set(realm, x, y + 1, z, chiseled);
                set(realm, x, y + 2, z, lantern);
                set(realm, x - 1, y, z, tiles);
                set(realm, x + 1, y, z, tiles);
            }
        }
    }

    private static void set(ServerLevel realm, int x, int y, int z, BlockState state) {
        realm.setBlock(new BlockPos(x, y, z), state, 2);
    }

    /**
     * 在 center 周围随机撒 count 块碑（开发命令 / 快速布景用）。
     *
     * @return 实际立起来的数量
     */
    public static int scatter(ServerLevel realm, BlockPos center, int radius, int count, RandomSource random) {
        int built = 0;
        for (int i = 0; i < count * 12 && built < count; i++) {
            int x = center.getX() + random.nextInt(radius * 2 + 1) - radius;
            int z = center.getZ() + random.nextInt(radius * 2 + 1) - radius;
            realm.getChunk(x >> 4, z >> 4);
            if (tryBuild(realm, x, z, random)) {
                built++;
            }
        }
        LOGGER.info("[Stele] 在 ({}, {}) 周围 {} 格内立起 {} 块碑", center.getX(), center.getZ(), radius, built);
        return built;
    }
}
