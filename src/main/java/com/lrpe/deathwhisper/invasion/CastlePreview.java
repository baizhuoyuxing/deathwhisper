package com.lrpe.deathwhisper.invasion;

import com.mojang.brigadier.Command;
import com.mojang.logging.LogUtils;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.templatesystem.LiquidSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.slf4j.Logger;

/**
 * 城堡预览：把外部大型城堡的结构分块直接压进世界，用于目测换掉王座厅之后的效果。
 *
 * <p>结构文件来自 The Lost Castle（Team Remastered，LGPL-3.0），共九块，按
 * 上/中/下三排、左/中/右三列命名；单块就有约 45×48×45，本身就是一座带塔楼与城墙的多层堡。
 * 这里只做“摆放”，不参与任何玩法坐标（Boss 落点、魂匣、传送门仍是王座厅原有那套）。
 */
public final class CastlePreview {

    private static final Logger LOGGER = LogUtils.getLogger();

    /** 九块结构的分块名，与 data/deathwhisper/structure/castle/*.nbt 对应。 */
    public static final String[] PIECES = {
            "castle_mm", "castle_ml", "castle_mr",
            "castle_tm", "castle_tl", "castle_tr",
            "castle_bm", "castle_bl", "castle_br"
    };

    private CastlePreview() {
    }

    /** 结构 id 前缀：data/deathwhisper/structure/castle/<piece>.nbt */
    private static ResourceLocation idOf(String piece) {
        return ResourceLocation.fromNamespaceAndPath("deathwhisper", "castle/" + piece);
    }

    /**
     * 把一块城堡压在 origin 处，并先掏空同名体积，避免半埋进地形。
     *
     * @return 放置成功返回结构高度（格），失败返回 -1
     */
    public static int place(ServerLevel level, BlockPos origin, String piece) {
        StructureTemplate template = level.getStructureManager().get(idOf(piece)).orElse(null);
        if (template == null) {
            LOGGER.warn("[Castle] 结构模板缺失：{}", idOf(piece));
            return -1;
        }
        Vec3i size = template.getSize();
        int floorY = origin.getY() - 4;
        clearBox(level, origin.getX(), floorY, origin.getZ(), size.getX(), 6 + size.getY(), size.getZ());

        StructurePlaceSettings settings = new StructurePlaceSettings()
                .setIgnoreEntities(true)
                .setLiquidSettings(LiquidSettings.IGNORE_WATERLOGGING);
        boolean placed = template.placeInWorld(level, origin, origin, settings, level.getRandom(), 3);
        LOGGER.info("[Castle] {} 尺寸 {} 原点 {} placeInWorld={}", piece, size, origin, placed);
        return placed ? size.getY() : -1;
    }

    /** 掏出直接可用的空地，城堡不会一半陷进山里。 */
    private static void clearBox(ServerLevel level, int x0, int y0, int z0, int sx, int sy, int sz) {
        for (int x = 0; x < sx; x++) {
            for (int z = 0; z < sz; z++) {
                for (int y = 0; y < sy; y++) {
                    BlockPos p = new BlockPos(x0 + x, y0 + y, z0 + z);
                    if (!level.getBlockState(p).isAir()) {
                        level.setBlock(p, Blocks.AIR.defaultBlockState(), 2);
                    }
                }
            }
        }
    }

    /** 命令入口：在执行者附近按“地表高度”落地一块，并把尺寸回显到聊天栏。 */
    public static int placeAt(CommandSourceStack source, String piece) {
        ServerPlayer player = source.getPlayer();
        ServerLevel level = source.getLevel();
        int x;
        int z;
        if (player != null) {
            x = player.getBlockX() - 20;
            z = player.getBlockZ() - 20;
        } else {
            BlockPos p = BlockPos.containing(source.getPosition());
            x = p.getX();
            z = p.getZ();
        }
        // 先把覆盖到的区块强制加载/生成，heightmap 才有真实地表；否则取到的是空表
        StructureTemplate template = level.getStructureManager().get(idOf(piece)).orElse(null);
        if (template == null) {
            source.sendFailure(Component.literal("结构缺失：" + piece));
            return 0;
        }
        Vec3i size = template.getSize();
        for (int cx = x >> 4; cx <= (x + size.getX() - 1) >> 4; cx++) {
            for (int cz = z >> 4; cz <= (z + size.getZ() - 1) >> 4; cz++) {
                level.getChunk(cx, cz);
            }
        }
        int groundY = level.getHeight(Heightmap.Types.WORLD_SURFACE, x + size.getX() / 2, z + size.getZ() / 2);
        groundY = Math.max(level.getMinBuildHeight() + 8, Math.min(groundY, level.getMaxBuildHeight() - size.getY() - 2));
        BlockPos foot = new BlockPos(x, groundY, z);

        int height = place(level, foot, piece);
        if (height < 0) {
            source.sendFailure(Component.literal("结构缺失：" + piece));
            return 0;
        }
        final int shownY = groundY;
        source.sendSuccess(() -> Component.literal("已摆放 " + piece + "，高 " + height
                + " 格，西北角 " + foot.toShortString() + "（地表 y=" + shownY + "）"), true);
        return Command.SINGLE_SUCCESS;
    }
}
