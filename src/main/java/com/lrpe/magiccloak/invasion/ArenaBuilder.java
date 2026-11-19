package com.lrpe.magiccloak.invasion;

import com.lrpe.magiccloak.realm.RealmBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

/**
 * 王座厅：把 {@code data/magiccloak/structure/undead_stronghold/throne_hall.nbt}
 * 一次性摆在亡灵领域的固定坐标上。
 *
 * <p>为什么不走 worldgen：首领落点、入口门、收束门三者必须逐格对齐，随机放置拿不到这个精度。
 * 这里先按 Heightmap 把 61×65 的场地整平到最高地表，再把结构整体压上去，
 * 保证柱子不会半埋、台面不会悬空。
 */
public final class ArenaBuilder {

    /** 结构文件 id（对应 data/magiccloak/structure/undead_stronghold/throne_hall.nbt）。 */
    public static final ResourceLocation HALL_ID =
            ResourceLocation.fromNamespaceAndPath("magiccloak", "undead_stronghold/throne_hall");

    /** 结构西北角的世界坐标：结构 x −30…30、z 0…64 正好落在入口门 (0,0) 正前方。 */
    public static final int ORIGIN_X = -30;
    public static final int ORIGIN_Z = 0;

    /** 收束门基点：台前 2 格，保证 48 格吸取半径罩得住整个厅。 */
    public static final int COLLAPSE_Z = 44;

    private ArenaBuilder() {
    }

    /** 开发用：无条件重建一次王座厅（老存档里已经生成过首领时靠它补建）。 */
    public static boolean rebuild(ServerLevel realm, SoulInvasionState state) {
        state.debugResetArena();
        return ensureBuilt(realm, state);
    }

    /**
     * 确保王座厅已生成；同一个存档只做一次。
     *
     * @return {@code true} 表示本次真的建好了
     */
    public static boolean ensureBuilt(ServerLevel realm, SoulInvasionState state) {
        if (state.isArenaBuilt()) {
            return false;
        }
        StructureTemplate template = realm.getStructureManager().get(HALL_ID).orElse(null);
        if (template == null) {
            return false;
        }
        Vec3i size = template.getSize();
        int baseY = flatten(realm, ORIGIN_X, ORIGIN_Z, size.getX(), size.getZ());

        BlockPos origin = new BlockPos(ORIGIN_X, baseY, ORIGIN_Z);
        StructurePlaceSettings settings = new StructurePlaceSettings()
                .setIgnoreEntities(false)
                .setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING);
        boolean placed = template.placeInWorld(realm, origin, origin, settings, realm.random, 2);
        if (placed) {
            state.markArenaBuilt();
        }
        return placed;
    }

    /**
     * 把整片场地抬到区域内最高地表，返回台基的 y。
     *
     * <p>只填空、不削山——削山会破坏地形噪声的一致性，抬到最高点最省事，
     * 边缘自然形成一圈台地。
     */
    private static int flatten(ServerLevel level, int x0, int z0, int sx, int sz) {
        int peak = 0;
        for (int x = 0; x < sx; x++) {
            for (int z = 0; z < sz; z++) {
                peak = Math.max(peak, level.getHeight(Heightmap.Types.WORLD_SURFACE, x0 + x, z0 + z));
            }
        }
        BlockState fill = RealmBlocks.SORROW_SAND.get().defaultBlockState();
        for (int x = 0; x < sx; x++) {
            for (int z = 0; z < sz; z++) {
                int h = level.getHeight(Heightmap.Types.WORLD_SURFACE, x0 + x, z0 + z);
                for (int y = h; y < peak; y++) {
                    level.setBlock(new BlockPos(x0 + x, y, z0 + z), fill, 2);
                }
            }
        }
        return peak;
    }
}
