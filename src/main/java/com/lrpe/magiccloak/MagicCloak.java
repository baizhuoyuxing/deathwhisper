package com.lrpe.magiccloak;

import com.lrpe.magiccloak.proto.ProtoCreativeTab;
import com.lrpe.magiccloak.proto.ProtoEntities;
import com.lrpe.magiccloak.proto.ProtoItems;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/**
 * 「亡语」模组入口（modid 沿用 magiccloak）。
 */
@Mod(MagicCloak.MODID)
public class MagicCloak {
    public static final String MODID = "magiccloak";

    public MagicCloak(IEventBus modEventBus) {
        // 阶段 0/1：验证物品、实体与创造标签
        ProtoItems.ITEMS.register(modEventBus);
        ProtoEntities.ENTITY_TYPES.register(modEventBus);
        ProtoCreativeTab.TABS.register(modEventBus);
    }
}
