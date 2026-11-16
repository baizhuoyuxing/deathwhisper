package com.lrpe.magiccloak;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

/**
 * 「亡语」模组入口（modid 沿用 magiccloak）。
 * 阶段 0 最小骨架：后续在其上注册物品、方块、维度与事件。
 */
@Mod(MagicCloak.MODID)
public class MagicCloak {
    public static final String MODID = "magiccloak";

    public MagicCloak(IEventBus modEventBus) {
        // 阶段 0 最小骨架：暂无注册项
    }
}
