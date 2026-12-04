package com.lrpe.deathwhisper.invasion;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.network.BossBannerPayload;
import com.lrpe.deathwhisper.network.OpenStoryBookPayload;
import com.lrpe.deathwhisper.realm.RealmDimensions;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * 开发者命令（需 OP/创造，权限等级 2）：
 * <ul>
 *   <li>{@code /deathwhisper portal}：直接进入入侵期并在玩家当前位置建立主世界↔亡灵领域配对传送门，
 *       用于跳过漫长的自然取魂过程（自然触发需 3000 点摄魂），验证传送门双向往返。</li>
 *   <li>{@code /deathwhisper reset}：把状态机拉回收集期、进度清零。</li>
 *   <li>{@code /deathwhisper soul <n>}：把摄魂进度直接设成 n（必须低于阈值），用于验证 HUD 进度条。</li>
 *   <li>{@code /deathwhisper arena}：强制重建亡灵领域里的王座厅（老存档里已经生成过首领时靠它补建）。</li>
 * </ul>
 */
@EventBusSubscriber(modid = Deathwhisper.MODID)
public class DevCommandEvents {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        LiteralArgumentBuilder<CommandSourceStack> root = Commands.literal("deathwhisper");

        root.then(Commands.literal("portal")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    ServerLevel overworld = context.getSource().getServer().overworld();

                    SoulInvasionState state = SoulInvasionState.get(overworld);
                    state.forceInvasion();
                    // 调试：先清掉旧门和已选落点，让本次建门重新随机
                    int purged = InvasionManager.purgePortals(context.getSource().getServer());
                    state.clearArrivalPoint();
                    // 与自然触发走同一条播报路径，便于联调时看到「入侵之门」台词
                    BlockPos gate = InvasionManager.buildMainPortal(overworld, player.blockPosition());
                    InvasionAnnouncer.broadcastGate(overworld.getServer(), gate);

                    final int shownPurged = purged;
                    final String spot = "(" + gate.getX() + ", " + gate.getZ() + ")";
                    context.getSource().sendSuccess(
                            () -> Component.literal("入侵传送门已建立（清掉旧门 " + shownPurged
                                    + " 座），主世界门随机落在 " + spot),
                            true);
                    return Command.SINGLE_SUCCESS;
                }));

        root.then(Commands.literal("reset")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    SoulInvasionState.get(context.getSource().getServer().overworld()).debugReset();
                    context.getSource().sendSuccess(
                            () -> Component.literal("状态机已回到收集期，摄魂进度清零"),
                            true);
                    return Command.SINGLE_SUCCESS;
                }));

        // 调试：直接把入侵状态推到「已结束」，用于验证通关后的荒原之门等后置内容
        root.then(Commands.literal("finish")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    SoulInvasionState.get(context.getSource().getServer().overworld()).finish();
                    context.getSource().sendSuccess(
                            () -> Component.literal("入侵状态已置为结束（不播放结局演出）"),
                            true);
                    return Command.SINGLE_SUCCESS;
                }));

        // 调试：等价于「通关后用书下蹲右键」，走同一个 PlayerRealmGate 入口
        root.then(Commands.literal("gate")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    boolean handled = PlayerRealmGate.handle(context.getSource().getLevel(), player);
                    context.getSource().sendSuccess(
                            () -> Component.literal(handled ? "已切换荒原之门" : "尚未通关，荒原之门不可用"),
                            true);
                    return handled ? Command.SINGLE_SUCCESS : 0;
                }));

        root.then(Commands.literal("soul")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    SoulInvasionState state = SoulInvasionState.get(
                            context.getSource().getServer().overworld());
                    final int progress = state.getProgress();
                    final String phase = state.getPhase().name();
                    context.getSource().sendSuccess(
                            () -> Component.literal("摄魂进度 " + progress + " / "
                                    + SoulInvasionState.INVASION_THRESHOLD + "，阶段 " + phase),
                            false);
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.argument("amount",
                                IntegerArgumentType.integer(0, SoulInvasionState.INVASION_THRESHOLD - 1))
                        .executes(context -> {
                            int amount = IntegerArgumentType.getInteger(context, "amount");
                            SoulInvasionState state = SoulInvasionState.get(
                                    context.getSource().getServer().overworld());
                            state.debugSetProgress(amount);

                            final int shown = amount;
                            context.getSource().sendSuccess(
                                    () -> Component.literal("摄魂进度设为 " + shown + " / "
                                            + SoulInvasionState.INVASION_THRESHOLD),
                                    true);
                            return Command.SINGLE_SUCCESS;
                        })));

        // 调试：只给执行者播一次首领登场大字，用来单独验字体/排版，不影响入侵状态
        root.then(Commands.literal("banner")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    PacketDistributor.sendToPlayer(player,
                            new BossBannerPayload(InvasionManager.BANNER_KEY, 240));
                    context.getSource().sendSuccess(
                            () -> Component.literal("已播放大字（12 秒，仅自己可见）"),
                            false);
                    return Command.SINGLE_SUCCESS;
                }));

        // 调试：只重放首领遗言与落幕旁白，不改入侵状态（用于校对台词）
        root.then(Commands.literal("ending")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    EndingSequence.replayLinesOnly(context.getSource().getServer());
                    context.getSource().sendSuccess(
                            () -> Component.literal("开始重放结局台词（不影响入侵状态）"),
                            false);
                    return Command.SINGLE_SUCCESS;
                }));

        root.then(Commands.literal("arena")                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    MinecraftServer server = context.getSource().getServer();
                    ServerLevel realm = server.getLevel(RealmDimensions.UNDEAD_REALM);
                    if (realm == null) {
                        context.getSource().sendFailure(Component.literal("亡灵领域未加载"));
                        return 0;
                    }
                    SoulInvasionState state = SoulInvasionState.get(server.overworld());
                    boolean built = ArenaBuilder.rebuild(realm, state);
                    context.getSource().sendSuccess(
                            () -> Component.literal(built
                                    ? "崖堡已重建：x −86…64 / z −83…123（实机看看厅有多大）"
                                    : "崖堡重建失败（结构文件缺失）"),
                            true);
                    return built ? Command.SINGLE_SUCCESS : 0;
                }));

        // 调试：手动放出一波「带翼龙的傀儡波」，不用等 5 分钟，也不看收集期状态
        root.then(Commands.literal("pterowave")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    ServerLevel level = (ServerLevel) player.level();
                    int spawned = PuppetSpawnerEvents.debugWave(level, player);
                    context.getSource().sendSuccess(
                            () -> Component.literal("已放出调试波次：3 只亡灵傀儡 + 2 只骸骨翼龙（实际生成 "
                                    + spawned + " 只）"),
                            true);
                    return Command.SINGLE_SUCCESS;
                }));

        // 调试：直接把《亡语残卷》整篇长卷摊开（等价于手持书右键），用于校对排版
        root.then(Commands.literal("book")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    ServerPlayer player = context.getSource().getPlayerOrException();
                    PacketDistributor.sendToPlayer(player, new OpenStoryBookPayload());
                    context.getSource().sendSuccess(
                            () -> Component.literal("已摊开《亡语残卷》（仅自己可见）"), false);
                    return Command.SINGLE_SUCCESS;
                }));

        // 调试：扫一整根建筑柱，按「实心段 / 空气段」打出每段的起止 Y 与方块 id，
        // 用来核对城堡内部真实的地板高度（nbt 里量出来的 local Y 和实机不一定一致）
        root.then(Commands.literal("probe")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("x", IntegerArgumentType.integer())
                        .then(Commands.argument("z", IntegerArgumentType.integer())
                                .executes(context -> {
                                    int x = IntegerArgumentType.getInteger(context, "x");
                                    int z = IntegerArgumentType.getInteger(context, "z");
                                    ServerLevel realm = context.getSource().getServer()
                                            .getLevel(RealmDimensions.UNDEAD_REALM);
                                    if (realm == null) {
                                        context.getSource().sendFailure(Component.literal("亡灵领域未加载"));
                                        return 0;
                                    }
                                    int y0 = 60;
                                    int y1 = 126;
                                    boolean solid = !realm.getBlockState(new net.minecraft.core.BlockPos(x, y0, z)).isAir();
                                    int runStart = y0;
                                    StringBuilder sb = new StringBuilder();
                                    for (int y = y0 + 1; y <= y1; y++) {
                                        boolean now = !realm.getBlockState(new net.minecraft.core.BlockPos(x, y, z)).isAir();
                                        if (now != solid || y == y1) {
                                            var state = realm.getBlockState(new net.minecraft.core.BlockPos(
                                                    x, solid ? y - 1 : runStart, z));
                                            sb.append(solid ? "实" : "空").append(' ')
                                                    .append(runStart).append('-').append(y - 1)
                                                    .append(solid ? " " + state.getBlock().builtInRegistryHolder()
                                                            .key().location() : "")
                                                    .append(" | ");
                                            if (now != solid) {
                                                runStart = y;
                                                solid = now;
                                            }
                                        }
                                    }
                                    String line = "列 x=" + x + " z=" + z + " : " + sb;
                                    com.mojang.logging.LogUtils.getLogger().info(line);
                                    context.getSource().sendSuccess(() -> Component.literal(line), false);
                                    return Command.SINGLE_SUCCESS;
                                }))));

        // 调试：把外部大型城堡的分块压在玩家脚下，用来目测替换王座厅后的效果
        root.then(Commands.literal("castle")
                .requires(source -> source.hasPermission(2))
                .executes(context -> CastlePreview.placeAt(context.getSource(), "castle_mm"))
                .then(Commands.argument("piece", StringArgumentType.word())
                        .suggests((context, builder) -> SharedSuggestionProvider.suggest(CastlePreview.PIECES, builder))
                        .executes(context -> CastlePreview.placeAt(
                                context.getSource(), StringArgumentType.getString(context, "piece")))));

        // 调试：清光所有亡灵增援（傀儡/翼龙/射手/黑铠），不碰首领。
        // 老存档里挂机刷出来的几百只亡灵可以靠它一次性清掉，卡顿立刻回落。
        root.then(Commands.literal("purge")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    MinecraftServer server = context.getSource().getServer();
                    int removed = 0;
                    for (ServerLevel level : server.getAllLevels()) {
                        removed += discardAll(level, UndeadPuppet.class);
                        removed += discardAll(level, com.lrpe.deathwhisper.undead.SkeletalPterosaur.class);
                        removed += discardAll(level, com.lrpe.deathwhisper.undead.WraithArcher.class);
                        removed += discardAll(level, com.lrpe.deathwhisper.undead.BlackguardTitan.class);
                    }
                    final int n = removed;
                    context.getSource().sendSuccess(
                            () -> Component.literal("已清除亡灵增援 " + n + " 只（首领保留）"), true);
                    return Command.SINGLE_SUCCESS;
                }));

        // 调试：在玩家周围撒一批荒原石碑，用来目测碑型与密度（自然生成是进区块时按概率补的）
        root.then(Commands.literal("stele")
                .requires(source -> source.hasPermission(2))
                .executes(context -> stele(context, 24, 24))
                .then(Commands.argument("count", IntegerArgumentType.integer(1, 200))
                        .executes(context -> stele(context, IntegerArgumentType.getInteger(context, "count"), 24))
                        .then(Commands.argument("radius", IntegerArgumentType.integer(4, 200))
                                .executes(context -> stele(context,
                                        IntegerArgumentType.getInteger(context, "count"),
                                        IntegerArgumentType.getInteger(context, "radius"))))));

        // 调试：手动执行一次「进入维度清扫掉落物」，用来验证规则是否生效
        root.then(Commands.literal("sweep")
                .requires(source -> source.hasPermission(2))
                .executes(context -> {
                    ServerLevel realm = context.getSource().getServer().getLevel(RealmDimensions.UNDEAD_REALM);
                    if (realm == null) {
                        context.getSource().sendFailure(Component.literal("亡灵领域未加载"));
                        return 0;
                    }
                    int n = RealmBorderEvents.clearDroppedItems(realm);
                    context.getSource().sendSuccess(
                            () -> Component.literal("荒原吞掉了 " + n + " 件掉落物"), false);
                    return n >= 0 ? Command.SINGLE_SUCCESS : 0;
                }));

        event.getDispatcher().register(root);
    }

    private static int stele(com.mojang.brigadier.context.CommandContext<CommandSourceStack> context,
                             int count, int radius) {
        ServerPlayer player = context.getSource().getPlayer();
        if (player == null) {
            context.getSource().sendFailure(Component.literal("需要由玩家执行"));
            return 0;
        }
        if (!(player.level() instanceof ServerLevel level)
                || !level.dimension().equals(RealmDimensions.UNDEAD_REALM)) {
            context.getSource().sendFailure(Component.literal("石碑只能在亡灵领域里撒"));
            return 0;
        }
        int built = SteleDecorator.scatter(level, player.blockPosition(), radius, count,
                level.getRandom());
        final int shown = built;
        context.getSource().sendSuccess(
                () -> Component.literal("已在 " + radius + " 格范围内立起 " + shown + " 块石碑"), true);
        return built > 0 ? Command.SINGLE_SUCCESS : 0;
    }

    /** 把某个维度里某类生物全部移除，返回移除数量。 */
    private static <T extends net.minecraft.world.entity.Entity> int discardAll(
            ServerLevel level, Class<T> type) {
        java.util.List<T> list = level.getEntitiesOfClass(type, new net.minecraft.world.phys.AABB(
                -3.0E7, -256, -3.0E7, 3.0E7, 320, 3.0E7));
        for (T entity : list) {
            entity.discard();
        }
        return list.size();
    }
}

