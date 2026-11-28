package com.lrpe.deathwhisper.proto;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.invasion.RealmPortalEntity;
import com.lrpe.deathwhisper.invasion.SoulPortalEntity;
import com.lrpe.deathwhisper.invasion.UndeadPuppet;
import com.lrpe.deathwhisper.gear.SoulFireArrow;
import com.lrpe.deathwhisper.undead.BlackguardTitan;
import com.lrpe.deathwhisper.undead.Necromancer;
import com.lrpe.deathwhisper.undead.SkeletalPterosaur;
import com.lrpe.deathwhisper.undead.SoulShard;
import com.lrpe.deathwhisper.undead.WraithArcher;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 实体注册：亡灵傀儡、三种亡灵生物、灵魂碎片与传送门。
 */
public class ProtoEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, Deathwhisper.MODID);

    /** 阶段 2 系统 B：亡灵傀儡；新模型原始高 84px，渲染缩放后约 1.95 格，视线约在面部 1.60。 */
    public static final DeferredHolder<EntityType<?>, EntityType<UndeadPuppet>> UNDEAD_PUPPET =
            ENTITY_TYPES.register("undead_puppet", () ->
                    EntityType.Builder.<UndeadPuppet>of(UndeadPuppet::new, MobCategory.MONSTER)
                            .sized(0.6F, 1.95F)
                            .eyeHeight(1.60F)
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

    /** 普通怪「游魂射手」：悬浮幽魂弓手，0.7×1.9（模型视觉约 1.88 格）。 */
    public static final DeferredHolder<EntityType<?>, EntityType<WraithArcher>> WRAITH_ARCHER =
            ENTITY_TYPES.register("wraith_archer", () ->
                    EntityType.Builder.<WraithArcher>of(WraithArcher::new, MobCategory.MONSTER)
                            .sized(0.7F, 1.9F)
                            .eyeHeight(1.55F)
                            .build("wraith_archer"));

    /** 空中小怪「骸骨翼龙」：叼走活物送到傀儡身边围攻，1.4×1.7（翼展建模约 5.5）。 */
    public static final DeferredHolder<EntityType<?>, EntityType<SkeletalPterosaur>> SKELETAL_PTEROSAUR =
            ENTITY_TYPES.register("skeletal_pterosaur", () ->
                    EntityType.Builder.<SkeletalPterosaur>of(SkeletalPterosaur::new, MobCategory.MONSTER)
                            .sized(1.4F, 1.7F)
                            .clientTrackingRange(10)
                            .build("skeletal_pterosaur"));

    /** 精英怪「黑铠殓骸」：铁傀儡式重甲坦克，1.2×2.7。 */
    public static final DeferredHolder<EntityType<?>, EntityType<BlackguardTitan>> BLACKGUARD_TITAN =
            ENTITY_TYPES.register("blackguard_titan", () ->
                    EntityType.Builder.<BlackguardTitan>of(BlackguardTitan::new, MobCategory.MONSTER)
                            .sized(1.2F, 2.7F)
                            .eyeHeight(2.4F)
                            .build("blackguard_titan"));

    /** 最终 Boss「亡灵法师」：三阶段施法型首领，1.0×3.6（模型 58 unit ≈ 3.6 格）。 */
    public static final DeferredHolder<EntityType<?>, EntityType<Necromancer>> NECROMANCER =
            ENTITY_TYPES.register("necromancer", () ->
                    EntityType.Builder.<Necromancer>of(Necromancer::new, MobCategory.MONSTER)
                            .sized(1.0F, 3.6F)
                            .eyeHeight(3.3F)
                            .clientTrackingRange(10)
                            .build("necromancer"));

    /** 游魂射手投掷的灵魂碎片：小型抛物线投掷物。 */    public static final DeferredHolder<EntityType<?>, EntityType<SoulShard>> SOUL_SHARD =
            ENTITY_TYPES.register("soul_shard", () ->
                    EntityType.Builder.<SoulShard>of(SoulShard::new, MobCategory.MISC)
                            .sized(0.3125F, 0.3125F)
                            .clientTrackingRange(4)
                            .updateInterval(10)
                            .build("soul_shard"));

    /** 游魂箭：玩家用弓/弩射出的箭矢，命中附加「魂火」。 */
    public static final DeferredHolder<EntityType<?>, EntityType<SoulFireArrow>> SOUL_FIRE_ARROW =
            ENTITY_TYPES.register("soul_fire_arrow", () ->
                    EntityType.Builder.<SoulFireArrow>of(SoulFireArrow::new, MobCategory.MISC)
                            .sized(0.5F, 0.5F)
                            .clientTrackingRange(4)
                            .updateInterval(20)
                            .build("soul_fire_arrow"));
}

