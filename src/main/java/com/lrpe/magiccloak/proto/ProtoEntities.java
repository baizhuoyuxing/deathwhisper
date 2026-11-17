package com.lrpe.magiccloak.proto;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.invasion.RealmPortalEntity;
import com.lrpe.magiccloak.invasion.SoulPortalEntity;
import com.lrpe.magiccloak.invasion.UndeadPuppet;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 实体注册：阶段 0 风险4 的「免疫 Boss」测试实体，以及阶段 2 系统 B 的亡灵傀儡。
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

    /** 阶段 2 系统 B：亡灵傀儡，沿用僵尸人形尺寸。 */
    public static final DeferredHolder<EntityType<?>, EntityType<UndeadPuppet>> UNDEAD_PUPPET =
            ENTITY_TYPES.register("undead_puppet", () ->
                    EntityType.Builder.<UndeadPuppet>of(UndeadPuppet::new, MobCategory.MONSTER)
                            .sized(0.6F, 1.95F)
                            .eyeHeight(1.74F)
                            .build("undead_puppet"));

    /** 阶段 2 系统 B：纯动画小传送门能量体，无碰撞、临时存在。 */
    public static final DeferredHolder<EntityType<?>, EntityType<SoulPortalEntity>> SOUL_PORTAL =
            ENTITY_TYPES.register("soul_portal", () ->
                    EntityType.Builder.<SoulPortalEntity>of(SoulPortalEntity::new, MobCategory.MISC)
                            .sized(1.0F, 1.0F)
                            .build("soul_portal"));

    /** 阶段 4：入侵主传送门，宽 4 格、高 4 格，玩家走入触发跨维度传送。 */
    public static final DeferredHolder<EntityType<?>, EntityType<RealmPortalEntity>> REALM_PORTAL =
            ENTITY_TYPES.register("realm_portal", () ->
                    EntityType.Builder.<RealmPortalEntity>of(RealmPortalEntity::new, MobCategory.MISC)
                            .sized(4.0F, 4.0F)
                            .clientTrackingRange(12)
                            .build("realm_portal"));
}
