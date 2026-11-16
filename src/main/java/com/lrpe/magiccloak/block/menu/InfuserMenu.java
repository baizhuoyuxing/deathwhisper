package com.lrpe.magiccloak.block.menu;

import com.lrpe.magiccloak.block.entity.InfuserBlockEntity;
import com.lrpe.magiccloak.component.CloakBuff;
import com.lrpe.magiccloak.registry.ModDataComponents;
import com.lrpe.magiccloak.registry.ModItems;
import com.lrpe.magiccloak.registry.ModMenuTypes;
import com.lrpe.magiccloak.recipe.BuffDefinitions;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.Container;

import javax.annotation.Nullable;

/**
 * 灌注台容器菜单：魔石 + 白色羊毛地毯 + 已灌入药水 → 对应披风。
 *
 * <p>三个容器槽（魔石 / 地毯 / 成品）+ 玩家背包。药水效果是方块实体状态而非槽位，
 * 必须先潜行右键灌入与魔石效果匹配的药水，成品槽才会生成披风。
 */
public class InfuserMenu extends AbstractContainerMenu {
    public static final int SLOT_STONE = 0;
    public static final int SLOT_CARPET = 1;
    public static final int SLOT_RESULT = 2;
    public static final int PLAYER_INV_START = 3;
    public static final int PLAYER_HOTBAR_START = 30;
    public static final int TOTAL_SLOTS = 39;

    private final Container container;
    @Nullable
    private final InfuserBlockEntity blockEntity;

    public InfuserMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new SimpleContainer(3), null);
    }

    public InfuserMenu(int containerId, Inventory playerInventory, Container container) {
        this(containerId, playerInventory, container,
                container instanceof InfuserBlockEntity infuser ? infuser : null);
    }

    private InfuserMenu(int containerId, Inventory playerInventory, Container container,
                        @Nullable InfuserBlockEntity blockEntity) {
        super(ModMenuTypes.INFUSER.get(), containerId);
        this.container = container;
        this.blockEntity = blockEntity;
        checkContainerSize(container, 3);
        container.startOpen(playerInventory.player);

        // 魔石槽：仅接受魔石
        this.addSlot(new Slot(container, SLOT_STONE, 52, 18) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ModItems.MAGIC_STONE.get())
                        || stack.is(ModItems.GENERIC_MAGIC_STONE.get());
            }
        });
        // 地毯槽：仅接受白色羊毛地毯
        this.addSlot(new Slot(container, SLOT_CARPET, 52, 46) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(Items.WHITE_CARPET);
            }
        });
        // 成品槽：不可放入，取出时消耗材料
        this.addSlot(new Slot(container, SLOT_RESULT, 110, 30) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return false;
            }

            @Override
            public void onTake(Player player, ItemStack stack) {
                consumeMaterials();
                super.onTake(player, stack);
            }
        });

        // 玩家背包
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9,
                        8 + col * 18, 84 + row * 18));
            }
        }
        // 快捷栏
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 142));
        }

        this.createResult();
    }

    /**
     * 取出成品时消耗 1 个魔石与 1 个地毯，并刷新成品槽。
     */
    private void consumeMaterials() {
        container.removeItem(SLOT_STONE, 1);
        container.removeItem(SLOT_CARPET, 1);
        createResult();
    }

    @Override
    public void slotsChanged(Container changed) {
        super.slotsChanged(changed);
        createResult();
    }

    /**
     * 校验合成条件并填充成品槽：药水已灌入、魔石效果与药水匹配、地毯为白色羊毛地毯。
     */
    private void createResult() {
        ItemStack current = container.getItem(SLOT_RESULT);
        ItemStack result = ItemStack.EMPTY;

        ResourceLocation infused = blockEntity == null ? null : blockEntity.getInfusedEffectId();
        ItemStack stone = container.getItem(SLOT_STONE);
        ItemStack carpet = container.getItem(SLOT_CARPET);

        if (infused != null && !stone.isEmpty() && carpet.is(Items.WHITE_CARPET)) {
            CloakBuff buff = stone.get(ModDataComponents.CLOAK_BUFF.get());
            if (buff != null && buff.effect().is(infused)) {
                Item cloakItem = BuffDefinitions.isAllowed(buff.effect())
                        ? ModItems.MAGIC_CLOAK.get()
                        : ModItems.GENERIC_MAGIC_CLOAK.get();
                result = new ItemStack(cloakItem);
                result.set(ModDataComponents.CLOAK_BUFF.get(), buff);
            }
        }

        if (!ItemStack.isSameItemSameComponents(current, result)) {
            container.setItem(SLOT_RESULT, result);
            this.broadcastChanges();
        }
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        ItemStack result = ItemStack.EMPTY;
        Slot slot = this.slots.get(index);
        if (slot != null && slot.hasItem()) {
            ItemStack stack = slot.getItem();
            result = stack.copy();
            if (index <= SLOT_RESULT) {
                if (!this.moveItemStackTo(stack, PLAYER_INV_START, TOTAL_SLOTS, true)) {
                    return ItemStack.EMPTY;
                }
            } else if (!this.moveItemStackTo(stack, SLOT_STONE, SLOT_RESULT + 1, false)) {
                return ItemStack.EMPTY;
            }
            if (stack.isEmpty()) {
                slot.setByPlayer(ItemStack.EMPTY);
            } else {
                slot.setChanged();
            }
        }
        return result;
    }

    @Override
    public boolean stillValid(Player player) {
        return container.stillValid(player);
    }

    @Override
    public void removed(Player player) {
        super.removed(player);
        container.stopOpen(player);
    }
}
