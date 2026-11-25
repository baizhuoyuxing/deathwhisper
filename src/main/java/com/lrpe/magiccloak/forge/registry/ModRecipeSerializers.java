package com.lrpe.magiccloak.forge.registry;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.forge.recipe.StrictShapedRecipe;
import com.lrpe.magiccloak.forge.recipe.StrictShapedRecipeSerializer;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 自定义配方序列化器注册。目前只有一个严格有序配方（不接受镜像摆法）。
 */
public final class ModRecipeSerializers {
    public static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, MagicCloak.MODID);

    public static final DeferredHolder<RecipeSerializer<?>, RecipeSerializer<StrictShapedRecipe>> STRICT_SHAPED =
            RECIPE_SERIALIZERS.register("strict_shaped", StrictShapedRecipeSerializer::new);

    private ModRecipeSerializers() {
    }
}
