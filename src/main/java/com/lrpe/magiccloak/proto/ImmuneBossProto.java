package com.lrpe.magiccloak.proto;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;

/**
 * 阶段 0 风险4 验证实体：继承原版僵尸以复用其 AI、属性与渲染，
 * 仅作为「伤害免疫」机制的承载目标。免疫判定在事件处理器中完成。
 */
public class ImmuneBossProto extends Zombie {
    public ImmuneBossProto(EntityType<? extends Zombie> type, Level level) {
        super(type, level);
    }
}
