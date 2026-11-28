package com.lrpe.deathwhisper.forge.recipe;

import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipePattern;

/**
 * {@link StrictShapedRecipe} 的序列化器，字段与原版 {@code crafting_shaped} 完全一致，
 * 只是注册键为 {@code deathwhisper:strict_shaped}，走严格匹配。
 */
public final class StrictShapedRecipeSerializer implements RecipeSerializer<StrictShapedRecipe> {
    public static final MapCodec<StrictShapedRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                    Codec.STRING.optionalFieldOf("group", "").forGetter(StrictShapedRecipe::getGroup),
                    CraftingBookCategory.CODEC.fieldOf("category").orElse(CraftingBookCategory.MISC)
                            .forGetter(StrictShapedRecipe::category),
                    ShapedRecipePattern.MAP_CODEC.forGetter(recipe -> recipe.pattern),
                    ItemStack.STRICT_CODEC.fieldOf("result").forGetter(StrictShapedRecipe::resultOf),
                    Codec.BOOL.optionalFieldOf("show_notification", Boolean.TRUE)
                            .forGetter(StrictShapedRecipe::showNotification)
            ).apply(instance, StrictShapedRecipe::new));

    public static final StreamCodec<RegistryFriendlyByteBuf, StrictShapedRecipe> STREAM_CODEC = StreamCodec.of(
            StrictShapedRecipeSerializer::toNetwork, StrictShapedRecipeSerializer::fromNetwork);

    @Override
    public MapCodec<StrictShapedRecipe> codec() {
        return CODEC;
    }

    @Override
    public StreamCodec<RegistryFriendlyByteBuf, StrictShapedRecipe> streamCodec() {
        return STREAM_CODEC;
    }

    private static StrictShapedRecipe fromNetwork(RegistryFriendlyByteBuf buffer) {
        String group = buffer.readUtf();
        CraftingBookCategory category = buffer.readEnum(CraftingBookCategory.class);
        ShapedRecipePattern pattern = ShapedRecipePattern.STREAM_CODEC.decode(buffer);
        ItemStack result = ItemStack.STREAM_CODEC.decode(buffer);
        boolean showNotification = buffer.readBoolean();
        return new StrictShapedRecipe(group, category, pattern, result, showNotification);
    }

    private static void toNetwork(RegistryFriendlyByteBuf buffer, StrictShapedRecipe recipe) {
        buffer.writeUtf(recipe.getGroup());
        buffer.writeEnum(recipe.category());
        ShapedRecipePattern.STREAM_CODEC.encode(buffer, recipe.pattern);
        ItemStack.STREAM_CODEC.encode(buffer, StrictShapedRecipe.resultOf(recipe));
        buffer.writeBoolean(recipe.showNotification());
    }
}
