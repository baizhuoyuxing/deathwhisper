package com.lrpe.magiccloak.event;

import com.lrpe.magiccloak.registry.ModItems;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.EmptyLootItem;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.neoforged.neoforge.event.LootTableLoadEvent;

/**
 * 向掠夺者前哨站箱子战利品表注入一个独立的灵核心掉落池。
 *
 * <p>采用事件注入而非整体覆盖原版表，保留原版与其他模组的全部掉落。
 * 该池 roll 1 次：4 个核心各权重 1，空条目权重 8，因此约 1/3 概率产出
 * 一个随机灵核心，四种核心等概率。
 */
public final class OutpostLootHandler {
    private static final ResourceLocation OUTPOST_TABLE =
            ResourceLocation.withDefaultNamespace("chests/pillager_outpost");

    private OutpostLootHandler() {
    }

    public static void onLootTableLoad(LootTableLoadEvent event) {
        if (!event.getName().equals(OUTPOST_TABLE)) {
            return;
        }
        LootPool pool = LootPool.lootPool()
                .name("magiccloak_soul_cores")
                .setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(ModItems.WIND_CORE.get()).setWeight(1))
                .add(LootItem.lootTableItem(ModItems.FOREST_CORE.get()).setWeight(1))
                .add(LootItem.lootTableItem(ModItems.FIRE_CORE.get()).setWeight(1))
                .add(LootItem.lootTableItem(ModItems.MOUNTAIN_CORE.get()).setWeight(1))
                .add(EmptyLootItem.emptyItem().setWeight(8))
                .build();
        event.getTable().addPool(pool);
    }
}
