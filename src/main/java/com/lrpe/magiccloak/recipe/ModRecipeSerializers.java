package com.lrpe.magiccloak.recipe;

import com.lrpe.magiccloak.MagicCloak;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 模组自定义配方序列化器注册。
 * 两个配方均为工作台特殊配方，复用 {@link SimpleCraftingRecipeSerializer}。
 */
public class ModRecipeSerializers {
    public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, MagicCloak.MODID);

    /** 魔石合成序列化器。 */
    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<MagicStoneRecipe>> MAGIC_STONE =
            SERIALIZERS.register("magic_stone_recipe",
                    () -> new SimpleCraftingRecipeSerializer<>(MagicStoneRecipe::new));

    /** 披风合成序列化器。 */
    public static final DeferredHolder<RecipeSerializer<?>, SimpleCraftingRecipeSerializer<MagicCloakRecipe>> MAGIC_CLOAK =
            SERIALIZERS.register("magic_cloak_recipe",
                    () -> new SimpleCraftingRecipeSerializer<>(MagicCloakRecipe::new));
}
