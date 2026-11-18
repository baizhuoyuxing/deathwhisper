package com.lrpe.magiccloak.proto;

import com.lrpe.magiccloak.MagicCloak;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

/**
 * 给三只亡灵军团怪补上生成位置规则。
 *
 * <p>之前 biome 的 spawners 里配了 {@code magiccloak:undead_puppet}，但没注册
 * spawn placement，NeoForge 启动时会刷一条 ERROR —— 实际后果是该实体不受亮度、
 * 方块类型等任何限制，站在哪里都能刷。这里统一按原版怪物规则
 * （{@link Monster#checkMonsterSpawnRules}）来限制。
 *
 * <p>射手与黑铠目前没有 spawner 条目，但一并注册，免得以后加刷怪配置时又冒同一条告警。
 */
@EventBusSubscriber(modid = MagicCloak.MODID, bus = EventBusSubscriber.Bus.MOD)
public class ProtoSpawnPlacements {

    @SubscribeEvent
    public static void onRegisterSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(
                ProtoEntities.UNDEAD_PUPPET.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);

        event.register(
                ProtoEntities.WRAITH_ARCHER.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);

        event.register(
                ProtoEntities.BLACKGUARD_TITAN.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
