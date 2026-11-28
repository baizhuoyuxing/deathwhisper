package com.lrpe.deathwhisper.forge.recipe;

import com.lrpe.deathwhisper.forge.registry.ModRecipeSerializers;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapedRecipePattern;
import net.minecraft.world.level.Level;

/**
 * 严格有序配方：只接受与 pattern 完全一致的摆法，既不镜像也不偏移。
 *
 * <p>原版 {@link ShapedRecipe} 的匹配走 {@code ShapedRecipePattern#matches}，该方法在
 * 图案非对称时会额外尝试一次水平镜像（{@code symmetrical = true}），这是硬编码行为，
 * 数据包没有开关。因此把这条配方换成自定义配方类型，自行逐格比对，只走非镜像分支。
 *
 * <p>继承 {@link ShapedRecipe} 而不是重新实现 {@code CraftingRecipe}，是为了让客户端配方书
 * 仍能通过 {@code instanceof ShapedRecipe} 拿到宽高与材料格，正常绘制摆放预览。
 */
public class StrictShapedRecipe extends ShapedRecipe {
    /** 图案中非空材料格的数量，用于和 CraftingInput 的材料数快速比对。 */
    private final int filledSlots;

    public StrictShapedRecipe(String group, CraftingBookCategory category, ShapedRecipePattern pattern,
                              ItemStack result, boolean showNotification) {
        super(group, category, pattern, result, showNotification);
        int filled = 0;
        for (Ingredient ingredient : pattern.ingredients()) {
            if (!ingredient.isEmpty()) {
                filled++;
            }
        }
        this.filledSlots = filled;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.STRICT_SHAPED.get();
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        if (input.ingredientCount() != this.filledSlots) {
            return false;
        }
        int width = this.pattern.width();
        int height = this.pattern.height();
        if (input.width() != width || input.height() != height) {
            return false;
        }
        NonNullList<Ingredient> ingredients = this.pattern.ingredients();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                if (!ingredients.get(x + y * width).test(input.getItem(x, y))) {
                    return false;
                }
            }
        }
        return true;
    }

    /** 供序列化复用；{@link ShapedRecipe#getResultItem} 在有序配方里与参数无关。 */
    static ItemStack resultOf(ShapedRecipe recipe) {
        return recipe.getResultItem((HolderLookup.Provider) null);
    }
}
