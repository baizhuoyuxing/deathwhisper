package com.lrpe.deathwhisper.forge;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.forge.registry.ForgeStationBlocks;
import com.lrpe.deathwhisper.proto.ProtoItems;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

/**
 * 铸剑台合成退料：四核心围住工作台合成铸剑台之后，四个核心原样退回玩家背包。
 *
 * <p>配方本身仍按普通工作台规则消耗材料（否则配不出来），这里在合成完成时补回，
 * 效果等价于「核心不消失」。背包塞不下时直接掉在玩家脚下，不会凭空吞掉。
 */
@EventBusSubscriber(modid = Deathwhisper.MODID)
public final class ForgeStationCraftEvents {

    private ForgeStationCraftEvents() {
    }

    @SubscribeEvent
    public static void onItemCrafted(PlayerEvent.ItemCraftedEvent event) {
        ItemStack crafted = event.getCrafting();
        if (!crafted.is(ForgeStationBlocks.FORGE_STATION_ITEM.get())) {
            return;
        }
        Player player = event.getEntity();
        refund(player, ProtoItems.WIND_CORE.get());
        refund(player, ProtoItems.FOREST_CORE.get());
        refund(player, ProtoItems.FIRE_CORE.get());
        refund(player, ProtoItems.MOUNTAIN_CORE.get());
    }

    /** 把单件材料退回背包；背包满则掉落在玩家脚下。 */
    private static void refund(Player player, Item item) {
        ItemStack stack = new ItemStack(item);
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }
}
