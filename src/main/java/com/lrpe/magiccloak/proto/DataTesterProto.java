package com.lrpe.magiccloak.proto;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 阶段 0 验证：右键操作挂在主世界的 {@link ProtoSavedData}，
 * 并在动作栏回显当前字段，便于保存/重进后核对数据是否保留。
 */
public class DataTesterProto extends Item {
    public DataTesterProto(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide() && level instanceof ServerLevel serverLevel) {
            ProtoSavedData data = ProtoSavedData.get(serverLevel);
            data.recordInteraction(player.getGameProfile().getName(), level.getGameTime());
            player.displayClientMessage(Component.literal(
                    "[SavedData] counter=" + data.counter
                            + "  actor=" + data.lastActor
                            + "  odd=" + data.odd
                            + "  tick=" + data.lastTick), true);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }
}
