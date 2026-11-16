package com.lrpe.magiccloak.proto;

import com.lrpe.magiccloak.MagicCloak;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 阶段 0 风险4 验证用实体注册：一个可被攻击的「免疫 Boss」测试实体。
 */
public class ProtoEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, MagicCloak.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<ImmuneBossProto>> IMMUNE_BOSS =
            ENTITY_TYPES.register("immune_boss_proto", () ->
                    EntityType.Builder.<ImmuneBossProto>of(ImmuneBossProto::new, MobCategory.MONSTER)
                            .sized(0.6F, 1.95F)
                            .eyeHeight(1.74F)
                            .build("immune_boss_proto"));
}
