package com.lrpe.magiccloak.proto;

import com.lrpe.magiccloak.MagicCloak;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;

/**
 * 阶段 0 验证：右键在主世界与自定义维度「亡灵领域原型」之间往返传送。
 *
 * <p>维度由 datapack 的 {@code data/magiccloak/dimension/undead_realm_proto.json} 定义，
 * 服务端启动时自动加载进 LEVEL_STEM 注册表并创建对应 ServerLevel；
 * 这里通过 {@link ResourceKey} 取出目标维度，用 {@link DimensionTransition} + changeDimension 传送。
 */
public class DimensionTesterProto extends Item {
    /** 自定义维度的 ResourceKey，路径与 dimension JSON 文件名一致。 */
    public static final ResourceKey<Level> UNDEAD_REALM = ResourceKey.create(
            Registries.DIMENSION,
            ResourceLocation.fromNamespaceAndPath(MagicCloak.MODID, "undead_realm_proto"));

    public DimensionTesterProto(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && level instanceof ServerLevel currentLevel && player instanceof ServerPlayer serverPlayer) {
            ServerLevel targetLevel;
            if (currentLevel.dimension().equals(UNDEAD_REALM)) {
                // 已在亡灵领域，返回主世界
                targetLevel = currentLevel.getServer().overworld();
            } else {
                // 在主世界（或其他维度），进入亡灵领域
                targetLevel = currentLevel.getServer().getLevel(UNDEAD_REALM);
            }

            if (targetLevel == null) {
                return InteractionResultHolder.fail(stack);
            }

            // 动态维度的共享出生点不可靠（会埋进方块），改为确定性的 (0,0) 列地表落点
            Vec3 destination = safeSurfacePos(targetLevel, 0, 0);
            DimensionTransition transition = new DimensionTransition(
                    targetLevel,
                    destination,
                    Vec3.ZERO,
                    serverPlayer.getYRot(),
                    serverPlayer.getXRot(),
                    DimensionTransition.DO_NOTHING);
            serverPlayer.changeDimension(transition);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    /**
     * 计算指定列的安全地表落点：先强制加载该区块，再用 Heightmap 取最高阻挡方块上方的空气位置。
     * 平坦世界 (0,0) 列的深板岩顶面为 y=8，返回的脚部 y=9。
     */
    private static Vec3 safeSurfacePos(ServerLevel level, int x, int z) {
        level.getChunk(x >> 4, z >> 4);
        int surfaceY = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z);
        return new Vec3(x + 0.5, surfaceY, z + 0.5);
    }
}
