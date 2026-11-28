package com.lrpe.deathwhisper;

import com.lrpe.deathwhisper.effect.ProtoEffects;
import com.lrpe.deathwhisper.forge.registry.ForgeStationBlockEntities;
import com.lrpe.deathwhisper.forge.registry.ForgeStationBlocks;
import com.lrpe.deathwhisper.forge.registry.ForgeStationMenuTypes;
import com.lrpe.deathwhisper.forge.registry.ModRecipeSerializers;
import com.lrpe.deathwhisper.proto.ProtoCreativeTab;
import com.lrpe.deathwhisper.proto.ProtoEntities;
import com.lrpe.deathwhisper.proto.ProtoItems;
import com.lrpe.deathwhisper.proto.ProtoSounds;
import com.lrpe.deathwhisper.realm.RealmBlockEntities;
import com.lrpe.deathwhisper.realm.RealmBlocks;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/**
 * 「亡语」模组入口（modid 沿用 deathwhisper）。
 */
@Mod(Deathwhisper.MODID)
public class Deathwhisper {
    public static final String MODID = "deathwhisper";

    public Deathwhisper(IEventBus modEventBus) {
        // 阶段 0/1：验证物品、实体与创造标签
        ProtoItems.ITEMS.register(modEventBus);
        ProtoEntities.ENTITY_TYPES.register(modEventBus);
        ProtoCreativeTab.TABS.register(modEventBus);
        // 状态效果（游魂箭的「魂火」）
        ProtoEffects.EFFECTS.register(modEventBus);
        ProtoSounds.SOUNDS.register(modEventBus);
        // 阶段 3：铸剑工艺站方块/方块实体/菜单
        ForgeStationBlocks.BLOCKS.register(modEventBus);
        ForgeStationBlocks.BLOCK_ITEMS.register(modEventBus);
        ForgeStationBlockEntities.BLOCK_ENTITIES.register(modEventBus);
        ForgeStationMenuTypes.MENUS.register(modEventBus);
        // 自定义配方序列化器（严格有序配方，仅铸剑台一条）
        ModRecipeSerializers.RECIPE_SERIALIZERS.register(modEventBus);
        // 阶段 4：亡灵领域悲怨沙方块与魂匣
        RealmBlocks.BLOCKS.register(modEventBus);
        RealmBlocks.BLOCK_ITEMS.register(modEventBus);
        RealmBlockEntities.BLOCK_ENTITIES.register(modEventBus);
    }
}
