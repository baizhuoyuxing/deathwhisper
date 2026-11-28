package com.lrpe.deathwhisper.invasion;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.network.BossBannerPayload;
import com.lrpe.deathwhisper.realm.RealmDimensions;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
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
                    InvasionManager.buildMainPortal(overworld, player.blockPosition());

                    context.getSource().sendSuccess(
                            () -> Component.literal("入侵传送门已建立，主世界门在你东侧 2 格"),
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
                                    ? "王座厅已重建：x −30…30 / z 0…64"
                                    : "王座厅重建失败（结构文件缺失）"),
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

        event.getDispatcher().register(root);
    }
}

