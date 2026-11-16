package com.lrpe.magiccloak.recipe;

import com.lrpe.magiccloak.component.CloakBuff;
import com.lrpe.magiccloak.item.CloakModels;
import com.lrpe.magiccloak.registry.ModDataComponents;
import com.lrpe.magiccloak.registry.ModItems;
import net.minecraft.core.HolderLookup;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import java.util.Set;

/**
 * 披风合成：中心放魔石（定制或通用），其余 8 格放任意颜色羊毛。
 *
 * <p>产出的披风完整继承魔石的增益类型与等级：定制魔石产出定制披风
 * （预烘焙纹理、custom_model_data）；通用魔石产出通用披风（动态着色）。
 */
public class MagicCloakRecipe extends CustomRecipe {
    /** 中心格：魔石。 */
    public static final int STONE_SLOT = 4;
    /** 其余 8 格：任意颜色羊毛。 */
    private static final Set<Integer> WOOL_SLOTS = Set.of(0, 1, 2, 3, 5, 6, 7, 8);

    public MagicCloakRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        if (input.width() < 3 || input.height() < 3) {
            return false;
        }
        ItemStack stone = input.getItem(STONE_SLOT);
        boolean isStone = stone.is(ModItems.MAGIC_STONE.get())
                || stone.is(ModItems.GENERIC_MAGIC_STONE.get());
        if (!isStone || !stone.has(ModDataComponents.CLOAK_BUFF.get())) {
            return false;
        }
        for (int slot : WOOL_SLOTS) {
            if (!input.getItem(slot).is(ItemTags.WOOL)) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack stone = input.getItem(STONE_SLOT);
        CloakBuff buff = stone.get(ModDataComponents.CLOAK_BUFF.get());
        if (buff == null) {
            return ItemStack.EMPTY;
        }
        boolean generic = stone.is(ModItems.GENERIC_MAGIC_STONE.get());
        Item resultItem = generic
                ? ModItems.GENERIC_MAGIC_CLOAK.get()
                : ModItems.MAGIC_CLOAK.get();
        ItemStack result = new ItemStack(resultItem);
        result.set(ModDataComponents.CLOAK_BUFF.get(), buff);
        if (!generic) {
            CloakModels.applyModel(result, buff);
        }
        return result;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 3 && height >= 3;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.MAGIC_CLOAK.get();
    }
}
