package com.lrpe.magiccloak.registry;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.block.menu.InfuserMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.flag.FeatureFlags;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 菜单类型注册：灌注台容器菜单。
 */
public class ModMenuTypes {
    public static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, MagicCloak.MODID);

    public static final DeferredHolder<MenuType<?>, MenuType<InfuserMenu>> INFUSER =
            MENUS.register("infuser",
                    () -> new MenuType<>(InfuserMenu::new, FeatureFlags.VANILLA_SET));
}
