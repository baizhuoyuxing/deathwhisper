package com.lrpe.magiccloak.invasion;

import com.lrpe.magiccloak.MagicCloak;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

/**
 * 开发者命令（需 OP/创造，权限等级 2）：
 * <ul>
 *   <li>{@code /magiccloak portal}：直接进入入侵期并在玩家当前位置建立主世界↔亡灵领域配对传送门，
 *       用于跳过漫长的自然取魂过程（自然触发需 6000 次取魂），验证传送门双向往返。</li>
 *   <li>{@code /magiccloak soul <n>}：把摄魂进度直接设成 n（必须低于阈值），用于验证 HUD 进度条。</li>
 * </ul>
 */
@EventBusSubscriber(modid = MagicCloak.MODID)
public class DevCommandEvents {

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("magiccloak")
                        .then(Commands.literal("portal")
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
                                }))
                        .then(Commands.literal("reset")
                                .requires(source -> source.hasPermission(2))
                                .executes(context -> {
                                    SoulInvasionState.get(context.getSource().getServer().overworld()).debugReset();
                                    context.getSource().sendSuccess(
                                            () -> Component.literal("状态机已回到收集期，摄魂进度清零"),
                                            true);
                                    return Command.SINGLE_SUCCESS;
                                }))
                        .then(Commands.literal("soul")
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
                                        }))));
    }
}
