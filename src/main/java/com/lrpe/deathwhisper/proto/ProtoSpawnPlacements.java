package com.lrpe.deathwhisper.proto;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.undead.SkeletalPterosaur;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

/**
 * 给三只亡灵军团怪补上生成位置规则。
 *
 * <p>四种亡灵（含飞行的骸骨翼龙）统一按原版怪物规则
 * （{@link Monster#checkMonsterSpawnRules}）限制：ON_GROUND + 地表高度图。
 * 翼龙落点取地表空气格，生成后可自行起飞。
 */
@EventBusSubscriber(modid = Deathwhisper.MODID, bus = EventBusSubscriber.Bus.MOD)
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

        event.register(
                ProtoEntities.SKELETAL_PTEROSAUR.get(),
                SpawnPlacementTypes.ON_GROUND,
                Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
                Monster::checkMonsterSpawnRules,
                RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
