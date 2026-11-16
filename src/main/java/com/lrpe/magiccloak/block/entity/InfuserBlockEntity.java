package com.lrpe.magiccloak.block.entity;

import com.lrpe.magiccloak.block.menu.InfuserMenu;
import com.lrpe.magiccloak.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;
import net.minecraft.world.ContainerHelper;
import net.minecraft.world.MenuProvider;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.effect.MobEffect;

import javax.annotation.Nullable;

/**
 * 灌注台方块实体：存储魔石 / 羊毛地毯 / 成品披风三个槽位，以及当前灌入的药水效果。
 *
 * <p>药水效果以注册名持久化，决定锅内液面颜色与可合成的披风属性。
 * 客户端通过方块更新包同步药水效果，用于渲染液面。
 */
public class InfuserBlockEntity extends BlockEntity implements Container, MenuProvider {
    public static final int SLOT_STONE = 0;
    public static final int SLOT_CARPET = 1;
    public static final int SLOT_RESULT = 2;
    public static final int CONTAINER_SIZE = 3;

    private NonNullList<ItemStack> items =
            NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
    @Nullable
    private ResourceLocation infusedEffect;

    public InfuserBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.INFUSER.get(), pos, state);
    }

    @Nullable
    public ResourceLocation getInfusedEffectId() {
        return infusedEffect;
    }

    @Nullable
    public Holder<MobEffect> getInfusedEffect() {
        if (infusedEffect == null || this.level == null) {
            return null;
        }
        return net.minecraft.core.registries.BuiltInRegistries.MOB_EFFECT
                .getHolder(infusedEffect).orElse(null);
    }

    public void setInfusedEffect(ResourceLocation effectId) {
        this.infusedEffect = effectId;
        setChanged();
        if (this.level != null) {
            this.level.sendBlockUpdated(this.worldPosition, getBlockState(), getBlockState(), 3);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ContainerHelper.saveAllItems(tag, this.items, registries);
        if (infusedEffect != null) {
            tag.putString("InfusedEffect", infusedEffect.toString());
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        this.items = NonNullList.withSize(CONTAINER_SIZE, ItemStack.EMPTY);
        ContainerHelper.loadAllItems(tag, this.items, registries);
        if (tag.contains("InfusedEffect")) {
            this.infusedEffect = ResourceLocation.tryParse(tag.getString("InfusedEffect"));
        }
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = new CompoundTag();
        if (infusedEffect != null) {
            tag.putString("InfusedEffect", infusedEffect.toString());
        }
        return tag;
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

    @Override
    public Component getDisplayName() {
        return Component.translatable("block.magiccloak.infuser");
    }

    @Nullable
    @Override
    public AbstractContainerMenu createMenu(int containerId, Inventory inventory, Player player) {
        return new InfuserMenu(containerId, inventory, this);
    }
}
