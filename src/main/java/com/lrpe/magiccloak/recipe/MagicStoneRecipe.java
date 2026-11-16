package com.lrpe.magiccloak.recipe;

import com.lrpe.magiccloak.component.CloakBuff;
import com.lrpe.magiccloak.item.CloakModels;
import com.lrpe.magiccloak.registry.ModDataComponents;
import com.lrpe.magiccloak.registry.ModItems;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;

import java.util.Set;

/**
 * 魔石合成：中心放增益药水，第一行第二格放能量方块（圆石/矿石），其余 7 格放圆石。
 *
 * <p>接受任意有益药水（{@link MobEffect#isBeneficial()}）：原版 12 增益产出
 * 定制魔石（预烘焙纹理、custom_model_data）；其他模组增益产出通用魔石（ItemColor 动态着色）。
 */
public class MagicStoneRecipe extends CustomRecipe {
    /** 中心格：药水（线性索引，3x3 网格）。 */
    public static final int POTION_SLOT = 4;
    /** 第一行第二格：能量方块。 */
    public static final int ENERGY_SLOT = 1;
    /** 其余 7 格：圆石。 */
    private static final Set<Integer> STONE_SLOTS = Set.of(0, 2, 3, 5, 6, 7, 8);

    public MagicStoneRecipe(CraftingBookCategory category) {
        super(category);
    }

    @Override
    public boolean matches(CraftingInput input, Level level) {
        if (input.width() < 3 || input.height() < 3) {
            return false;
        }
        // 中心：含任意有益效果的药水
        Holder<MobEffect> buff = BuffDefinitions.extractBeneficial(input.getItem(POTION_SLOT));
        if (buff == null) {
            return false;
        }
        // 第一行第二格：有效能量方块
        if (BuffDefinitions.energyOf(input.getItem(ENERGY_SLOT)) < 1) {
            return false;
        }
        // 其余 7 格：必须全部是圆石
        for (int slot : STONE_SLOTS) {
            if (!input.getItem(slot).is(Blocks.COBBLESTONE.asItem())) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        Holder<MobEffect> buff = BuffDefinitions.extractBeneficial(input.getItem(POTION_SLOT));
        int energy = BuffDefinitions.energyOf(input.getItem(ENERGY_SLOT));
        if (buff == null || energy < 1) {
            return ItemStack.EMPTY;
        }
        CloakBuff cloakBuff = new CloakBuff(buff, energy);
        boolean custom = BuffDefinitions.isAllowed(buff);
        Item resultItem = custom ? ModItems.MAGIC_STONE.get() : ModItems.GENERIC_MAGIC_STONE.get();
        ItemStack result = new ItemStack(resultItem);
        result.set(ModDataComponents.CLOAK_BUFF.get(), cloakBuff);
        if (custom) {
            CloakModels.applyModel(result, cloakBuff);
        }
        return result;
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return width >= 3 && height >= 3;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRecipeSerializers.MAGIC_STONE.get();
    }
}
