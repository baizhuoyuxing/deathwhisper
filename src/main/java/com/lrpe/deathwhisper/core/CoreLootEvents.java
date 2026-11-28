package com.lrpe.deathwhisper.core;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.proto.ProtoItems;
import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.predicates.LootItemRandomChanceCondition;
import net.minecraft.world.level.storage.loot.providers.number.ConstantValue;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.LootTableLoadEvent;
import net.neoforged.neoforge.registries.DeferredItem;

/**
 * 阶段 3 系统 C：把四核心分别注入主世界不同难度结构的宝箱，按探索难度梯度分布。
 *
 * <p>监听 {@link LootTableLoadEvent}，在原版宝箱表加载时追加一个独立掉落池：
 * <ul>
 *   <li>风之核心 → 掠夺者前哨站（最易，地表）</li>
 *   <li>林之核心 → 丛林神庙</li>
 *   <li>火之核心 → 废弃矿井</li>
 *   <li>山之核心 → 远古城市（最深最险）</li>
 * </ul>
 * 核心为推进铸剑的关键材料，掉落池 rolls=1、每个条目 50% 概率开出 1 个核心；
 * 探索门槛在于定位并攻克结构本身，同时保留一定反复探索的动机。
 */
@EventBusSubscriber(modid = Deathwhisper.MODID)
public class CoreLootEvents {
    /** 结构宝箱表 → 该结构产出的核心。 */
    private static final Map<ResourceLocation, DeferredItem<ElementCore>> CORE_BY_TABLE = new LinkedHashMap<>();

    static {
        CORE_BY_TABLE.put(ResourceLocation.parse("minecraft:chests/pillager_outpost"), ProtoItems.WIND_CORE);
        CORE_BY_TABLE.put(ResourceLocation.parse("minecraft:chests/jungle_temple"), ProtoItems.FOREST_CORE);
        CORE_BY_TABLE.put(ResourceLocation.parse("minecraft:chests/abandoned_mineshaft"), ProtoItems.FIRE_CORE);
        CORE_BY_TABLE.put(ResourceLocation.parse("minecraft:chests/ancient_city"), ProtoItems.MOUNTAIN_CORE);
    }

    @SubscribeEvent
    public static void onLootTableLoad(LootTableLoadEvent event) {
        DeferredItem<ElementCore> core = CORE_BY_TABLE.get(event.getName());
        if (core == null) {
            return;
        }
        LootPool pool = LootPool.lootPool()
                .name("deathwhisper_core_pool")
                .setRolls(ConstantValue.exactly(1.0F))
                .add(LootItem.lootTableItem(core.get())
                        .when(LootItemRandomChanceCondition.randomChance(0.5F)))
                .build();
        event.getTable().addPool(pool);
    }
}
