package com.lrpe.magiccloak.registry;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.component.CloakBuff;
import com.lrpe.magiccloak.item.CloakModels;
import com.lrpe.magiccloak.recipe.BuffDefinitions;
import com.lrpe.magiccloak.proto.ForbiddenBookProto;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 模组专属创造模式标签页：在独立分类中列出全部魔法披风与魔石变体。
 * 定制区：12 种正面增益各 4 个能量等级，共 48 披风 + 48 魔石；
 * 另有通用魔石 / 披风，用于兼容任意模组的有益药水（动态着色）。
 */
public class ModCreativeTabs {
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MagicCloak.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MAGIC_CLOAK_TAB =
            TABS.register("magic_cloak_tab", () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.magiccloak.magic_cloak_tab"))
                    .icon(() -> new ItemStack(ModItems.MAGIC_CLOAK.get()))
                    .displayItems((parameters, output) -> {
                        // 第一区：48 个魔法披风，效果外层（每个效果排 L1..L4，再下一个效果）。
                        for (Holder<MobEffect> effect : BuffDefinitions.ALLOWED_BUFFS) {
                            for (int level = CloakBuff.MIN_LEVEL; level <= CloakBuff.MAX_LEVEL; level++) {
                                output.accept(stackWithBuff(ModItems.MAGIC_CLOAK.get(), effect, level));
                            }
                        }
                        // 第二区：48 个魔石，同样效果外层、等级内层。
                        for (Holder<MobEffect> effect : BuffDefinitions.ALLOWED_BUFFS) {
                            for (int level = CloakBuff.MIN_LEVEL; level <= CloakBuff.MAX_LEVEL; level++) {
                                output.accept(stackWithBuff(ModItems.MAGIC_STONE.get(), effect, level));
                            }
                        }
                        // 第三区：通用魔石 / 披风（无组件灰度模板，用于兼容任意模组药水；
                        // 合成带效果后由 ItemColor 动态着色）。
                        output.accept(new ItemStack(ModItems.GENERIC_MAGIC_STONE.get()));
                        output.accept(new ItemStack(ModItems.GENERIC_MAGIC_CLOAK.get()));
                        // 第四区：风林火山灵核心（前哨站箱子专属材料）。
                        output.accept(new ItemStack(ModItems.WIND_CORE.get()));
                        output.accept(new ItemStack(ModItems.FOREST_CORE.get()));
                        output.accept(new ItemStack(ModItems.FIRE_CORE.get()));
                        output.accept(new ItemStack(ModItems.MOUNTAIN_CORE.get()));
                        // 第五区：魔法灌注台方块（披风唯一合成处）。
                        output.accept(new ItemStack(ModBlocks.INFUSER_ITEM.get()));
                        // 阶段 0 验证：自定义物品多页成书。
                        output.accept(ForbiddenBookProto.createBook());
                    })
                    .build());

    /**
     * 构建一个带指定增益组件的物品堆。
     */
    private static ItemStack stackWithBuff(Item item, Holder<MobEffect> effect, int level) {
        ItemStack stack = new ItemStack(item);
        CloakBuff buff = new CloakBuff(effect, level);
        stack.set(ModDataComponents.CLOAK_BUFF.get(), buff);
        CloakModels.applyModel(stack, buff);
        return stack;
    }
}
