package com.lrpe.magiccloak.forge.registry;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.forge.entity.ForgeStationBlockEntity;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 铸剑工艺站方块实体类型注册。
 */
public class ForgeStationBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, MagicCloak.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<ForgeStationBlockEntity>> FORGE_STATION =
            BLOCK_ENTITIES.register("forge_station", () -> BlockEntityType.Builder
                    .of(ForgeStationBlockEntity::new, ForgeStationBlocks.FORGE_STATION.get())
                    .build(null));
}
