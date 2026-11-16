package com.lrpe.magiccloak.proto;

import net.minecraft.world.item.Item;

/**
 * 阶段 0 风险4 验证用「诛王剑」：代表正式版唯一能伤害 Boss 的四凝之剑。
 * 最小原型阶段仅作为可被伤害事件识别的标记物品，不实现剑的属性。
 */
public class SlayerSwordProto extends Item {
    public SlayerSwordProto(Properties properties) {
        super(properties);
    }
}
