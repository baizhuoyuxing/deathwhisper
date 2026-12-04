package com.lrpe.deathwhisper.invasion;

import com.lrpe.deathwhisper.realm.RealmBlocks;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.tags.BlockTags;import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.WallTorchBlock;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.slf4j.Logger;

/**
 * 整座城堡：把 Dark Fantasy Castle 的六块结构拼成一座 150×182×206 的崖堡，
 * 铺进亡灵领域后做一遍"废墟化"处理。
 *
 * <p>素材来自 Bloxelizer 上的 Dark Fantasy Castle（作者 MrMiniMoi，原 .litematic 160×192×208、
 * 736,587 方块），由 {@code tools/litematic_to_structure.py} 解码裁剪成 x150×y182×z206，
 * 按 x2×z3 拆成六块 nbt。解码时已把水/岩浆/火焰/下界门等会流动或消失的方块换成空气，
 * 把草地/泥土/黏土压成灵魂沙，并去掉了草木植被。
 *
 * <p>做旧只做方块级风化：原作者这座建筑本身就是完整的，屋顶塌方/墙体开洞那套是按旧城堡
 * 61×65 的厅写死的坐标，套过来只会砸穿新厅，已停用。
 */
public final class CastleBuilder {

    private static final Logger LOGGER = LogUtils.getLogger();

    public static final int SIZE_X = 150;
    public static final int SIZE_Y = 182;
    public static final int SIZE_Z = 206;

    /** 城堡内部大厅的局部中心（实测空腔质心）——Boss 战与魂匣都以它为锚。 */
    public static final int HALL_LOCAL_X = 86;
    public static final int HALL_LOCAL_Z = 115;

    /** 大厅站立面所在的结构局部 y（地板层 y61~63 的上表面）。 */
    public static final int HALL_LOCAL_FLOOR_Y = 64;

    /** 一块结构在世界里的落点：相对城堡最小角的 dx/dz（y 一律 0）。 */
    private record Piece(String name, int dx, int dz) {
    }

    private static final Piece[] PIECES = {
            new Piece("p00", 0, 0),
            new Piece("p01", 0, 69),
            new Piece("p02", 0, 138),
            new Piece("p10", 75, 0),
            new Piece("p11", 75, 69),
            new Piece("p12", 75, 138),
    };

    private CastleBuilder() {
    }

    private static ResourceLocation id(String name) {
        return ResourceLocation.fromNamespaceAndPath("deathwhisper", "castlex/" + name);
    }

    /**
     * 铺九块结构。
     *
     * @return 成功铺上的块数
     */
    public static int placePieces(ServerLevel level, BlockPos origin) {
        int ok = 0;
        for (Piece p : PIECES) {
            StructureTemplate t = level.getStructureManager().get(id(p.name())).orElse(null);
            if (t == null) {
                LOGGER.warn("[Castle] 缺结构 {}", p.name());
                continue;
            }
            BlockPos at = origin.offset(p.dx(), 0, p.dz());
            StructurePlaceSettings s = new StructurePlaceSettings()
                    .setRotation(Rotation.NONE)
                    .setIgnoreEntities(true)
                    .setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING);
            if (t.placeInWorld(level, at, at, s, level.random, 2)) {
                ok++;
            } else {
                LOGGER.warn("[Castle] 放置失败 {} @ {}", p.name(), at);
            }
        }
        LOGGER.info("[Castle] 六块已铺 {}/{}，范围 {}×{}×{}", ok, PIECES.length, SIZE_X, SIZE_Y, SIZE_Z);
        return ok;
    }

    /** jigsaw 占位方块在直接铺结构时不会自动变成 air，得手动清掉。 */
    private static void stripJigsaw(ServerLevel level, BlockPos origin) {
        int removed = 0;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int x = 0; x < SIZE_X; x++) {
            for (int z = 0; z < SIZE_Z; z++) {
                for (int y = 0; y < SIZE_Y; y++) {
                    m.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
                    if (level.getBlockState(m).is(Blocks.JIGSAW)) {
                        level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
                        removed++;
                    }
                }
            }
        }
        LOGGER.info("[Castle] 清掉 jigsaw 占位 {}", removed);
    }

    /**
     * 废墟化：方块级风化 + 结构级豁口 + 藤蔓蛛网碎石。
     *
     * @param seed 固定种子，保证同一个存档重建出来的废墟形状一致
     */
    public static void ruin(ServerLevel level, BlockPos origin, long seed) {
        RandomSource rnd = RandomSource.create(seed);
        long t0 = System.currentTimeMillis();

        // 只做露出地面那一段：地表以下的山基整片埋在悲怨沙里，风化它纯属浪费（也多花十几秒）。
        // 大厅站立面在局部 y64，往下留 24 格给外墙和门厅。
        final int minY = 40;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int weathered = 0;
        int vines = 0;
        int webs = 0;
        for (int x = 0; x < SIZE_X; x++) {
            for (int z = 0; z < SIZE_Z; z++) {
                for (int y = minY; y < SIZE_Y; y++) {
                    m.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
                    BlockState st = level.getBlockState(m);
                    if (st.isAir()) {
                        // 厅内侧壁与梁下挂蛛网（只在厅内高度带，屋顶外的空气不挂）
                        if (y >= 44 && y <= 96 && rnd.nextFloat() < 0.01f && solidNeighbours(level, m) >= 2) {
                            level.setBlock(m, Blocks.COBWEB.defaultBlockState(), 2);
                            webs++;
                        }
                        continue;
                    }
                    BlockState replaced = weather(st, rnd, y);
                    if (replaced != st) {
                        level.setBlock(m, replaced, 2);
                        weathered++;
                        if (replaced.isAir()) {
                            continue;
                        }
                    }
                    // 墙面挂藤：藤/须只长在朝外的实心面上
                    if (y >= 44 && y <= 110 && rnd.nextFloat() < 0.06f) {
                        if (hangVine(level, m, rnd)) {
                            vines++;
                        }
                    }
                }
            }
        }
        LOGGER.info("[Castle] 风化 {} 块，挂藤 {}，蛛网 {}，耗时 {}ms",
                weathered, vines, webs, System.currentTimeMillis() - t0);
    }

    private static int solidNeighbours(ServerLevel level, BlockPos p) {
        int n = 0;
        for (Direction d : Direction.Plane.HORIZONTAL) {
            if (!level.getBlockState(p.relative(d)).isAir()) {
                n++;
            }
        }
        if (!level.getBlockState(p.above()).isAir()) {
            n++;
        }
        if (!level.getBlockState(p.below()).isAir()) {
            n++;
        }
        return n;
    }

    /** 单块方块的风化规则：石材裂/苔化，木构塌落，灯灭，地毯扯掉。 */
    private static BlockState weather(BlockState st, RandomSource rnd, int ly) {
        Block b = st.getBlock();
        float f = rnd.nextFloat();

        // 这套素材的"体面"部分全靠亮的彩釉陶瓦/彩色混凝土撑（橙、青、紫、白一片），
        // 在亡灵领地里像刚刷完漆的样板房。统一压成黑石系：抛光黑石 / 黑石 / 裂纹黑石砖 / 深板岩瓦。
        // 黄色混凝土单独走下面的"鎏金残饰"规则，不在这里吃掉。
        String path = b.builtInRegistryHolder().key().location().getPath();
        boolean brightBuild = (path.contains("glazed_terracotta") || path.endsWith("_terracotta")
                || path.contains("purpur") || path.contains("_concrete") || path.contains("_concrete_powder")
                || path.contains("_wool"))
                && !path.equals("yellow_concrete");
        if (brightBuild) {
            // 台阶换成黑石台阶、其余换整块：原来 2043 块平滑石台阶是踩着走的地面，
            // 直接换成整块会把地面抬高，所以只看这几族彩色装饰件。
            if (b instanceof net.minecraft.world.level.block.SlabBlock) {
                return Blocks.POLISHED_BLACKSTONE_SLAB.defaultBlockState()
                        .setValue(net.minecraft.world.level.block.SlabBlock.TYPE,
                                st.getValue(net.minecraft.world.level.block.SlabBlock.TYPE));
            }
            if (f < 0.55f) return Blocks.POLISHED_BLACKSTONE.defaultBlockState();
            if (f < 0.75f) return Blocks.BLACKSTONE.defaultBlockState();
            if (f < 0.86f) return Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
            return Blocks.DEEPSLATE_TILES.defaultBlockState();
        }
        if (b == Blocks.STONE) {
            if (f < 0.26f) return Blocks.COBBLESTONE.defaultBlockState();
            if (f < 0.33f) return Blocks.MOSSY_COBBLESTONE.defaultBlockState();
            if (f < 0.38f) return Blocks.ANDESITE.defaultBlockState();
        }
        if (b == Blocks.STONE_BRICKS) {
            // 只换砖面，不再凿出空气：上一版 4% 的凿洞率把整面外墙打成了筛子，
            // 远看就像被炸空的玩具屋，完全不像"年久失修"。
            if (f < 0.26f) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
            if (f < 0.34f) return Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
        }
        if (b == Blocks.CHISELED_STONE_BRICKS) {
            if (f < 0.35f) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        }
        if (b == Blocks.COBBLESTONE) {
            if (f < 0.18f) return Blocks.MOSSY_COBBLESTONE.defaultBlockState();
        }
        if (b == Blocks.POLISHED_ANDESITE || b == Blocks.POLISHED_BLACKSTONE || b == Blocks.POLISHED_BLACKSTONE_BRICKS) {
            if (f < 0.18f) return Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        }
        if (b == Blocks.YELLOW_CONCRETE) {
            // 底座这一圈亮黄混凝土是结构作者拿来当"金饰"的，在废墟里像一圈发光的塑料边，
            // 直接压成旧石砖，只留极少数残存鎏金。
            if (f < 0.80f) return Blocks.STONE_BRICKS.defaultBlockState();
            if (f < 0.94f) return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
            return Blocks.GOLD_BLOCK.defaultBlockState();
        }
        if (b == Blocks.SEA_LANTERN) {
            // 海晶灯是这些青色小方块的真身，全灭太黑、全亮太新，七成灭掉、两成换暗海晶石。
            if (f < 0.85f) return Blocks.DARK_PRISMARINE.defaultBlockState();
            if (f < 0.95f) return Blocks.BLACKSTONE.defaultBlockState();
            return st;
        }
        if (b == Blocks.LIGHT_BLUE_WOOL || b == Blocks.LIGHT_BLUE_GLAZED_TERRACOTTA
                || b == Blocks.CYAN_GLAZED_TERRACOTTA || b == Blocks.LIGHT_BLUE_WALL_BANNER) {
            if (f < 0.75f) return Blocks.GRAY_WOOL.defaultBlockState();
            return Blocks.COBWEB.defaultBlockState();
        }
        if (b == Blocks.QUARTZ_PILLAR || b == Blocks.QUARTZ_BRICKS || b == Blocks.CHISELED_QUARTZ_BLOCK
                || b == Blocks.SMOOTH_QUARTZ || b == Blocks.QUARTZ_BLOCK) {
            // 白得发亮的石英柱换成黑石，别把整根柱子压成浅灰的花岗岩
            if (f < 0.45f) return Blocks.POLISHED_BLACKSTONE.defaultBlockState();
            if (f < 0.65f) return Blocks.BLACKSTONE.defaultBlockState();
            if (f < 0.78f) return Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        }
        if (b == Blocks.DARK_OAK_PLANKS || b == Blocks.SPRUCE_PLANKS
                || b == Blocks.DARK_OAK_STAIRS || b == Blocks.SPRUCE_STAIRS) {
            if (ly >= 110 && f < 0.06f) return Blocks.AIR.defaultBlockState();     // 高处的瓦/椽烂穿
        }
        if (b == Blocks.LANTERN) {
            if (f < 0.40f) return Blocks.AIR.defaultBlockState();                  // 灯掉
            if (f < 0.85f) {
                // 剩下的多数换成灵魂灯笼：冷蓝光，比暖橙的普通提灯更像"死人的房子"
                return Blocks.SOUL_LANTERN.defaultBlockState()
                        .setValue(LanternBlock.HANGING, st.getValue(LanternBlock.HANGING));
            }
            return st;
        }
        if (b == Blocks.CHAIN) {
            if (f < 0.40f) return Blocks.AIR.defaultBlockState();                  // 链断
        }
        if (b == Blocks.SHROOMLIGHT) {
            // 橙肉色的菌光体是这片区域里最扎眼的"亮砖"，八成压成深板岩瓦，只留两成当微光
            if (f < 0.80f) return Blocks.DEEPSLATE_TILES.defaultBlockState();
        }
        if (b == Blocks.RED_CARPET) {
            if (f < 0.40f) return Blocks.AIR.defaultBlockState();
        }
        if (b == Blocks.RED_STAINED_GLASS_PANE) {
            if (f < 0.30f) return Blocks.AIR.defaultBlockState();
        }
        if (b == Blocks.BOOKSHELF) {
            if (f < 0.25f) return Blocks.AIR.defaultBlockState();
        }
        // 白色混凝土/玻璃是这套素材拿来做"干净的新城堡"的亮色件，在亡灵领地里像刚刷完的涂料墙，
        // 整片压成深板岩；玻璃窗四成直接敲掉，剩下的留在框上漏风。
        if (b == Blocks.WHITE_CONCRETE || b == Blocks.WHITE_CONCRETE_POWDER) {
            if (f < 0.55f) return Blocks.DEEPSLATE_BRICKS.defaultBlockState();
            if (f < 0.75f) return Blocks.CRACKED_DEEPSLATE_BRICKS.defaultBlockState();
            if (f < 0.86f) return Blocks.DEEPSLATE_TILES.defaultBlockState();
            return Blocks.MOSSY_STONE_BRICKS.defaultBlockState();
        }
        if (b == Blocks.GLASS || b == Blocks.GLASS_PANE
                || b == Blocks.WHITE_STAINED_GLASS_PANE || b == Blocks.LIGHT_GRAY_STAINED_GLASS_PANE) {
            if (f < 0.45f) return Blocks.AIR.defaultBlockState();
        }
        // 地毯是生活痕迹的重灾区（尤其大厅那条紫毯），七成扯掉，剩下的踩成灰毯。
        if (st.is(BlockTags.WOOL_CARPETS)) {
            if (f < 0.90f) return Blocks.AIR.defaultBlockState();
            return Blocks.GRAY_CARPET.defaultBlockState();
        }
        // 原作者在地上铺了 120 块红石线当"血迹引路"。这里七成直接拆掉，
        // 剩下换成贴地的红地毯（干涸血痕），而不是绯红菌索——菌索要菌岩支撑，放上去会掉。
        if (b == Blocks.REDSTONE_WIRE) {
            if (f < 0.70f) return Blocks.AIR.defaultBlockState();
            return Blocks.RED_CARPET.defaultBlockState();
        }
        if (b == Blocks.REDSTONE_WALL_TORCH) {
            return Blocks.SOUL_WALL_TORCH.defaultBlockState()
                    .setValue(WallTorchBlock.FACING, st.getValue(WallTorchBlock.FACING));
        }
        if (b == Blocks.REDSTONE_TORCH) {
            return Blocks.SOUL_TORCH.defaultBlockState();
        }
        return st;
    }

    /** 在该方块外侧的某个空气面上挂一段藤。 */
    private static boolean hangVine(ServerLevel level, BlockPos p, RandomSource rnd) {
        Direction[] dirs = Direction.Plane.HORIZONTAL.stream().toArray(Direction[]::new);
        Direction d = dirs[rnd.nextInt(dirs.length)];
        BlockPos air = p.relative(d);
        if (!level.getBlockState(air).isAir()) {
            return false;
        }
        BlockState vine = Blocks.VINE.defaultBlockState()
                .setValue(VineBlock.getPropertyForFace(d.getOpposite()), true);
        level.setBlock(air, vine, 2);
        // 往下接着垂两三格
        int len = 1 + rnd.nextInt(3);
        for (int i = 1; i <= len; i++) {
            BlockPos down = air.below(i);
            if (!level.getBlockState(down).isAir()) {
                break;
            }
            level.setBlock(down, Blocks.VINE.defaultBlockState()
                    .setValue(VineBlock.UP, true)
                    .setValue(VineBlock.getPropertyForFace(d.getOpposite()), true), 2);
        }
        return true;
    }

    /** 屋顶塌方：挖一个半球状空洞，底部铺碎石。 */
    private static void roofCollapse(ServerLevel level, BlockPos origin, int lx, int ly, int lz, int r) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                for (int dy = -r; dy <= r / 2; dy++) {
                    if (dx * dx + dz * dz + dy * dy > r * r) {
                        continue;
                    }
                    int x = lx + dx;
                    int y = ly + dy;
                    int z = lz + dz;
                    if (x < 0 || x >= SIZE_X || z < 0 || z >= SIZE_Z || y < 1 || y >= SIZE_Y) {
                        continue;
                    }
                    m.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
                    if (!level.getBlockState(m).isAir()) {
                        level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
        // 塌下来的碎石堆在洞底下方
        for (int i = 0; i < 12; i++) {
            int x = lx + (int) (Math.random() * (2 * r + 1)) - r;
            int z = lz + (int) (Math.random() * (2 * r + 1)) - r;
            int y = ly - r / 2;
            if (x < 0 || x >= SIZE_X || z < 0 || z >= SIZE_Z || y < 1 || y >= SIZE_Y) {
                continue;
            }
            m.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
            if (!level.getBlockState(m).isAir()) {
                level.setBlock(m, Blocks.COBBLESTONE.defaultBlockState(), 2);
            }
        }
    }

    /**
     * 把一段城墙整块打穿：从 z 边界的 dz 方向往里挖，直到穿出墙内表面。
     *
     * @param lx0,lx1 豁口在局部的 x 范围
     * @param ly0,ly1 豁口高度
     * @param fromOutside 从最外缘算起的起挖 z（0 或 SIZE_Z-1 一侧）
     * @param depth 最多往里挖多少格
     */
    private static void wallBreach(ServerLevel level, BlockPos origin,
                                   int lx0, int lx1, int ly0, int ly1, int depth) {
        boolean north = lx0 < SIZE_X / 2;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int carved = 0;
        for (int x = lx0; x <= lx1; x++) {
            for (int y = ly0; y <= ly1; y++) {
                for (int i = 0; i < depth; i++) {
                    int z = north ? i : SIZE_Z - 1 - i;
                    m.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
                    if (!level.getBlockState(m).isAir()) {
                        level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
                        carved++;
                    }
                }
            }
        }
        LOGGER.info("[Castle] 城墙豁口 x {}~{} y {}~{} 挖掉 {}", lx0, lx1, ly0, ly1, carved);
    }

    /**
     * 清理原结构自带的"生活家具"。
     *
     * <p>这套素材是照"有人住的贵族城堡"搭的：55 个箱子、38 个木桶、37 个烟熏炉、
     * 40 多张床、20 块木告示牌、34 面旗帜、8 个种着花的花盆……堆在亡灵领域的王座厅里
     * 就是一堆违和物（玩家一眼就会问"这儿怎么有人做饭"）。
     * 这里按类别清：床/花盆/告示牌全拆，箱桶炉灶留两成当倒塌残骸，羊毛统一压成灰。
     */
    private static void stripFurnish(ServerLevel level, BlockPos origin, RandomSource rnd) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int removed = 0;
        int kept = 0;
        for (int x = 0; x < SIZE_X; x++) {
            for (int z = 0; z < SIZE_Z; z++) {
                for (int y = 0; y < SIZE_Y; y++) {
                    m.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
                    BlockState st = level.getBlockState(m);
                    if (st.isAir()) {
                        continue;
                    }
                    float f = rnd.nextFloat();
                    if (st.is(BlockTags.BEDS) || st.is(BlockTags.FLOWER_POTS)) {
                        level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
                        removed++;
                        continue;
                    }
                    if (st.is(BlockTags.STANDING_SIGNS) || st.is(BlockTags.WALL_SIGNS)) {
                        if (f < 0.75f) {
                            level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
                            removed++;
                        } else {
                            kept++;
                        }
                        continue;
                    }
                    if (st.is(BlockTags.BANNERS)) {
                        if (f < 0.85f) {
                            level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
                            removed++;
                        } else {
                            kept++;
                        }
                        continue;
                    }
                    if (st.is(BlockTags.WOOL)) {
                        if (f < 0.45f) {
                            level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
                            removed++;
                        } else {
                            level.setBlock(m, Blocks.GRAY_WOOL.defaultBlockState(), 2);
                            removed++;
                        }
                        continue;
                    }
                    Block b = st.getBlock();
                    if (b == Blocks.CHEST || b == Blocks.TRAPPED_CHEST || b == Blocks.BARREL) {
                        if (f < 0.75f) {
                            level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
                            removed++;
                        } else {
                            kept++;
                        }
                        continue;
                    }
                    if (b == Blocks.SMOKER || b == Blocks.FURNACE || b == Blocks.BLAST_FURNACE
                            || b == Blocks.GRINDSTONE || b == Blocks.CRAFTING_TABLE || b == Blocks.STONECUTTER
                            || b == Blocks.LECTERN || b == Blocks.COMPOSTER || b == Blocks.CAULDRON
                            || b == Blocks.WATER_CAULDRON || b == Blocks.BREWING_STAND || b == Blocks.JUKEBOX
                            || b == Blocks.BELL || b == Blocks.ANVIL || b == Blocks.CHIPPED_ANVIL) {
                        if (f < 0.80f) {
                            level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
                            removed++;
                        } else {
                            kept++;
                        }
                        continue;
                    }
                    if (b == Blocks.WALL_TORCH || b == Blocks.REDSTONE_WALL_TORCH || b == Blocks.TORCH) {
                        if (f < 0.6f) {
                            level.setBlock(m, Blocks.AIR.defaultBlockState(), 2);
                            removed++;
                        }
                    }
                }
            }
        }
        LOGGER.info("[Castle] 清家具 {} 块，保留残骸 {}", removed, kept);
    }

    /** 地面散落：碎石、碎木、悲怨沙侵入，以及零星的苔块。 */
    private static void floorDebris(ServerLevel level, BlockPos origin, RandomSource rnd) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        int n = 0;
        for (int x = 0; x < SIZE_X; x++) {
            for (int z = 0; z < SIZE_Z; z++) {
                for (int y = 1; y < 20; y++) {
                    m.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
                    BlockState st = level.getBlockState(m);
                    if (st.isAir() || !level.getBlockState(m.above()).isAir()) {
                        continue;
                    }
                    float f = rnd.nextFloat();
                    if (f < 0.030f) {
                        level.setBlock(m, Blocks.COBBLESTONE.defaultBlockState(), 2);
                        n++;
                    } else if (f < 0.055f) {
                        level.setBlock(m, Blocks.COBBLESTONE_SLAB.defaultBlockState(), 2);
                        n++;
                    } else if (f < 0.090f) {
                        level.setBlock(m, Blocks.MOSS_BLOCK.defaultBlockState(), 2);
                        n++;
                    } else if (f < 0.130f) {
                        level.setBlock(m, RealmBlocks.SORROW_SAND.get().defaultBlockState(), 2);
                        n++;
                    } else if (f < 0.145f) {
                        // 地上留几颗骷髅头：这是"亡灵领地"最便宜的识别符号
                        level.setBlock(m, Blocks.SKELETON_SKULL.defaultBlockState(), 2);
                        n++;
                    } else if (f < 0.165f) {
                        level.setBlock(m, Blocks.BONE_BLOCK.defaultBlockState(), 2);
                        n++;
                    }
                }
            }
        }
        LOGGER.info("[Castle] 地面散落 {}", n);
    }

}





