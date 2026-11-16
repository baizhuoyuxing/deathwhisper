package com.lrpe.magiccloak.registry;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.component.CloakBuff;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 模组自定义数据组件注册。
 */
public class ModDataComponents {
    public static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, MagicCloak.MODID);

    /**
     * 增益组件：魔石与披风均通过它存储 {@link CloakBuff}（增益类型 + 等级）。
     * 仅声明持久化 Codec，网络同步 Codec 由其自动派生。
     */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CloakBuff>> CLOAK_BUFF =
            COMPONENTS.registerComponentType(
                    "cloak_buff",
                    builder -> builder.persistent(CloakBuff.CODEC)
            );
}
