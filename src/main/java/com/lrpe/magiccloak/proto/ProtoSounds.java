package com.lrpe.magiccloak.proto;

import com.lrpe.magiccloak.MagicCloak;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 三只亡灵军团怪的专属叫声：待机 ambient、受伤 hurt、死亡 death。
 *
 * <p>音频都是 {@code assets/magiccloak/sounds/mob/<实体>/<用途>.ogg}，由
 * {@code assets/magiccloak/sounds.json} 映射到下面这些 event id。hurt / death 是用
 * ambient 原音升调、降调变出来的，不另生成素材。
 */
public final class ProtoSounds {

    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, MagicCloak.MODID);

    /** 亡灵傀儡：沙哑低吟，干枯喉咙里的气流。 */
    public static final DeferredHolder<SoundEvent, SoundEvent> PUPPET_AMBIENT = register("entity.magiccloak.undead_puppet.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> PUPPET_HURT = register("entity.magiccloak.undead_puppet.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> PUPPET_DEATH = register("entity.magiccloak.undead_puppet.death");

    /** 游魂射手：空灵呼哨，风中亡魂的叹息。 */
    public static final DeferredHolder<SoundEvent, SoundEvent> ARCHER_AMBIENT = register("entity.magiccloak.wraith_archer.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> ARCHER_HURT = register("entity.magiccloak.wraith_archer.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> ARCHER_DEATH = register("entity.magiccloak.wraith_archer.death");

    /** 黑铠殓骸：厚重金属摩擦与低频轰鸣。 */
    public static final DeferredHolder<SoundEvent, SoundEvent> TITAN_AMBIENT = register("entity.magiccloak.blackguard_titan.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> TITAN_HURT = register("entity.magiccloak.blackguard_titan.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> TITAN_DEATH = register("entity.magiccloak.blackguard_titan.death");

    /** 亡灵法师（最终 Boss）：低语诵咒、受创闷响、崩解长嘶。 */
    public static final DeferredHolder<SoundEvent, SoundEvent> NECRO_AMBIENT = register("entity.magiccloak.necromancer.ambient");
    public static final DeferredHolder<SoundEvent, SoundEvent> NECRO_HURT = register("entity.magiccloak.necromancer.hurt");
    public static final DeferredHolder<SoundEvent, SoundEvent> NECRO_DEATH = register("entity.magiccloak.necromancer.death");

    /** 亡灵法师技能音：暗影弹 / 灵魂漩涡 / 死亡凝视 / 召唤 / 相位闪现 / 阶段推进。 */
    public static final DeferredHolder<SoundEvent, SoundEvent> NECRO_BOLT = register("entity.magiccloak.necromancer.bolt");
    public static final DeferredHolder<SoundEvent, SoundEvent> NECRO_VORTEX = register("entity.magiccloak.necromancer.vortex");
    public static final DeferredHolder<SoundEvent, SoundEvent> NECRO_GAZE = register("entity.magiccloak.necromancer.gaze");
    public static final DeferredHolder<SoundEvent, SoundEvent> NECRO_SUMMON = register("entity.magiccloak.necromancer.summon");
    public static final DeferredHolder<SoundEvent, SoundEvent> NECRO_BLINK = register("entity.magiccloak.necromancer.blink");
    public static final DeferredHolder<SoundEvent, SoundEvent> NECRO_PHASE = register("entity.magiccloak.necromancer.phase");

    private ProtoSounds() {
    }

    /**
     * 注册一个自定义音效。event id 形如 {@code magiccloak:undead_puppet.ambient}，
     * {@code sounds.json} 里的 key 必须是同一个完整字符串
     * {@code entity.magiccloak.undead_puppet.ambient}——注意那边带 {@code entity.} 前缀，
     * 这里不带，两者是两个不同的命名空间条目，各自独立生效。
     */
    private static DeferredHolder<SoundEvent, SoundEvent> register(String path) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(MagicCloak.MODID, path);
        return SOUNDS.register(path, () -> SoundEvent.createVariableRangeEvent(id));
    }
}
