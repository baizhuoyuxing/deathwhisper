package com.lrpe.deathwhisper.forge;

import com.lrpe.deathwhisper.core.ElementCore;
import com.lrpe.deathwhisper.forge.entity.ForgeStationBlockEntity;
import com.lrpe.deathwhisper.forge.registry.ForgeStationMenuTypes;
import com.lrpe.deathwhisper.proto.ProtoItems;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;

/**
 * 铸剑工艺站菜单：破碎剑柄 + 风林火山四核心齐全 → 四凝之剑。
 *
 * <p>四个核心槽各自只接受对应元素的核心，剑柄槽只接受破碎剑柄，成品槽不可放入；
 * 取出成品时消耗剑柄与四个核心各一个。
 */
public class ForgeStationMenu extends AbstractContainerMenu {
    public static final int SLOT_HILT = 0;
    public static final int SLOT_WIND = 1;
    public static final int SLOT_FOREST = 2;
    public static final int SLOT_FIRE = 3;
    public static final int SLOT_MOUNTAIN = 4;
    public static final int SLOT_RESULT = 5;
    public static final int PLAYER_INV_START = 6;
    public static final int PLAYER_HOTBAR_START = 33;
    public static final int TOTAL_SLOTS = 42;

    private final Container container;

    public ForgeStationMenu(int containerId, Inventory playerInventory) {
        this(containerId, playerInventory, new SimpleContainer(6));
    }

    public ForgeStationMenu(int containerId, Inventory playerInventory, Container container) {
        super(ForgeStationMenuTypes.FORGE_STATION.get(), containerId);
        this.container = container;
        checkContainerSize(container, 6);
        container.startOpen(playerInventory.player);

        // 1-2-2-1 菱形魔法阵槽位。注意：Slot 的 x,y 是左上角，而背景图以节点中心画框，
        // 因此这里写装饰框左上角（节点中心 - 8）。
        // 顶部：剑柄；第二排：风(左)林(右)；第三排：火(左)山(右)；底部：成品
        // 顶部：剑柄（材料输入槽，变化时主动刷新成品）
        this.addSlot(new InputSlot(container, SLOT_HILT, 80, 18) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return stack.is(ProtoItems.BROKEN_HILT.get());
            }
        });

        int[][] corePos = {{54, 40}, {106, 40}, {54, 62}, {106, 62}};
        ElementCore.ElementType[] types = {
            ElementCore.ElementType.WIND, ElementCore.ElementType.FOREST,
            ElementCore.ElementType.FIRE, ElementCore.ElementType.MOUNTAIN
        };
        for (int i = 0; i < 4; i++) {
            final ElementCore.ElementType wanted = types[i];
            this.addSlot(new InputSlot(container, i + 1, corePos[i][0], corePos[i][1]) {
                @Override
                public boolean mayPlace(ItemStack stack) {
                    return stack.getItem() instanceof ElementCore core
                            && core.getElementType() == wanted;
                }
            });
        }

        // 成品槽：普通 Slot（不监听变化，避免 createResult 写成品时递归）；不可放入，取出时消耗材料
        this.addSlot(new Slot(container, SLOT_RESULT, 80, 84) {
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

        // 玩家背包（左上角对齐背景图装饰框：x=8+col*18，整组居中）
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 9; col++) {
                this.addSlot(new Slot(playerInventory, col + row * 9 + 9,
                        8 + col * 18, 110 + row * 18));
            }
        }
        // 快捷栏
        for (int col = 0; col < 9; col++) {
            this.addSlot(new Slot(playerInventory, col, 8 + col * 18, 168));
        }

        this.createResult();
    }

    private void consumeMaterials() {
        for (int i = 0; i < 5; i++) {
            container.removeItem(i, 1);
        }
        createResult();
    }

    @Override
    public void slotsChanged(Container changed) {
        super.slotsChanged(changed);
        createResult();
    }

    /** 剑柄与四核心槽均非空时，在成品槽生成四凝之剑。 */
    private void createResult() {
        ItemStack current = container.getItem(SLOT_RESULT);
        boolean allPresent = true;
        for (int i = 0; i < 5; i++) {
            if (container.getItem(i).isEmpty()) {
                allPresent = false;
                break;
            }
        }
        ItemStack result = allPresent ? new ItemStack(ProtoItems.QUAD_SWORD.get()) : ItemStack.EMPTY;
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
            } else if (!this.moveItemStackTo(stack, SLOT_HILT, SLOT_RESULT, false)) {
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

    /**
     * 材料输入槽：内容变化（普通点击或 shift 快速移动）时主动通知菜单刷新成品。
     *
     * <p>容器点击流程（handleContainerClick → clicked → doClick）本身不会调用
     * {@link #slotsChanged}，需由槽位在 setChanged 时触发，与原版 ItemCombinerMenu
     * 的输入容器在 setChanged 中回调 slotsChanged 同理。成品槽不使用本类，避免
     * createResult 写入成品时递归。
     */
    private abstract class InputSlot extends Slot {
        InputSlot(Container c, int slot, int x, int y) {
            super(c, slot, x, y);
        }

        @Override
        public void setChanged() {
            super.setChanged();
            ForgeStationMenu.this.slotsChanged(container);
        }
    }
}
