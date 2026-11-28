package com.lrpe.deathwhisper.forge.registry;

import com.lrpe.deathwhisper.Deathwhisper;
import com.lrpe.deathwhisper.forge.ForgeStationMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 铸剑工艺站菜单类型注册。
 */
public class ForgeStationMenuTypes {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, Deathwhisper.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<ForgeStationMenu>> FORGE_STATION =
            MENUS.register("forge_station",
                    () -> new MenuType<>(ForgeStationMenu::new, FeatureFlags.VANILLA_SET));
}
