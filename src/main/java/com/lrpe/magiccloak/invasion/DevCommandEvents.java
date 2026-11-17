package com.lrpe.magiccloak.invasion;

import com.lrpe.magiccloak.MagicCloak;
import com.mojang.brigadier.Command;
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
                                })));
    }
}
