package com.lrpe.deathwhisper.realm;

import com.lrpe.deathwhisper.Deathwhisper;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** 亡灵领域相关方块实体注册。 */
public class RealmBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, Deathwhisper.MODID);

    public static final DeferredHolder<BlockEntityType<?>, BlockEntityType<SoulPhylacteryBlockEntity>> SOUL_PHYLACTERY =
            BLOCK_ENTITIES.register("soul_phylactery", () -> BlockEntityType.Builder
                    .of(SoulPhylacteryBlockEntity::new, RealmBlocks.SOUL_PHYLACTERY.get())
                    .build(null));
}
