package com.lrpe.deathwhisper.forge.entity;

import com.lrpe.deathwhisper.core.ElementCore;
import com.lrpe.deathwhisper.forge.ForgeStationMenu;
import com.lrpe.deathwhisper.forge.registry.ForgeStationBlockEntities;
import com.lrpe.deathwhisper.proto.ProtoItems;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.WorldlyContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * 铸剑工艺站方块实体：存储风林火山四核心槽与一个成品剑槽。
 *
 * <p>成品是否生成由 {@link ForgeStationMenu} 根据四核心是否齐全决定；
 * 方块破坏时由方块负责掉落全部槽位内容。
 *
 * <p>实现 {@link WorldlyContainer} 是为了给自动化（漏斗/管道）立规矩：成品槽既不可
 * 被外部插入也不可被外部抽取。否则漏斗能从成品槽抽走四凝之剑而材料槽一个不消耗，
 * 变成无限刷剑。
 */
public class ForgeStationBlockEntity extends BlockEntity implements WorldlyContainer, MenuProvider {
    public static final int SLOT_HILT = 0;
    public static final int SLOT_WIND = 1;
    public static final int SLOT_FOREST = 2;
    public static final int SLOT_FIRE = 3;
    public static final int SLOT_MOUNTAIN = 4;
    public static final int SLOT_RESULT = 5;
    public static final int CONTAINER_SIZE = 6;

    private static final int[] ALL_SLOTS = {0, 1, 2, 3, 4, 5};

    private NonNullList<ItemStack> items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);

    public ForgeStationBlockEntity(BlockPos pos, BlockState state) {
        super(ForgeStationBlockEntities.FORGE_STATION.get(), pos, state);
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.items, registries);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, this.items, registries);
    }

    @Override
    public int getContainerSize() {
        return CONTAINER_SIZE;
    }

    @Override
    public boolean isEmpty() {
        for (ItemStack stack : items) {
            if (!stack.isEmpty()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public ItemStack getItem(int slot) {
        return items.get(slot);
    }

    @Override
    public ItemStack removeItem(int slot, int amount) {
        ItemStack result = ContainerHelper.removeItem(items, slot, amount);
        if (!result.isEmpty()) {
            setChanged();
        }
        return result;
    }

    @Override
    public ItemStack removeItemNoUpdate(int slot) {
        return ContainerHelper.takeItem(items, slot);
    }

    @Override
    public void setItem(int slot, ItemStack stack) {
        items.set(slot, stack);
        if (stack.getCount() > getMaxStackSize()) {
            stack.setCount(getMaxStackSize());
        }
        setChanged();
    }

    @Override
    public boolean stillValid(Player player) {
        return Container.stillValidBlockEntity(this, player);
    }

    @Override
    public void clearContent() {
        items.clear();
    }

    // ---- 自动化（漏斗/管道）访问规则 ----

    @Override
    public int[] getSlotsForFace(Direction side) {
        return ALL_SLOTS;
    }

    @Override
    public boolean canPlaceItemThroughFace(int index, ItemStack stack, @Nullable Direction direction) {
        return index != SLOT_RESULT && this.canPlaceItem(index, stack);
    }

    @Override
    public boolean canTakeItemThroughFace(int index, ItemStack stack, Direction direction) {
        // 成品槽禁止外部抽取：剑只能由玩家在界面里取走，取走时才会扣材料
        return index != SLOT_RESULT;
    }

    @Override
    public boolean canPlaceItem(int index, ItemStack stack) {
        return switch (index) {
            case SLOT_HILT -> stack.is(ProtoItems.BROKEN_HILT.get());
            case SLOT_WIND -> isCore(stack, ElementCore.ElementType.WIND);
            case SLOT_FOREST -> isCore(stack, ElementCore.ElementType.FOREST);
            case SLOT_FIRE -> isCore(stack, ElementCore.ElementType.FIRE);
            case SLOT_MOUNTAIN -> isCore(stack, ElementCore.ElementType.MOUNTAIN);
            default -> false;
        };
    }

    private static boolean isCore(ItemStack stack, ElementCore.ElementType type) {
        return stack.getItem() instanceof ElementCore core && core.getElementType() == type;
    }

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.deathwhisper.forge_station");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new ForgeStationMenu(containerId, inventory, this);
    }
}
