package com.lrpe.magiccloak.story;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.proto.ForbiddenBookProto;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/**
 * 阶段 1 叙事引导：傻子村民（nitwit）是获得《魔法禁书目录》的途径。
 *
 * <p>视觉：傻子村民加入世界时主手即拿着一本禁书，玩家一眼可辨；
 * 手上的书掉落概率设为 0，不会在死亡时自然掉落，统一由 {@link #onLivingDrops} 保底。
 *
 * <p>右键交互：每个傻子村民最多可交互 {@value #MAX_INTERACTIONS} 次，
 * 每次交互独立判定 {@value #GIVE_CHANCE} 概率；命中且手上仍有书时，把书交给玩家并清空主手，
 * 概率不叠加、无保底；已交互次数写入实体持久化数据（NeoForgeData）。
 *
 * <p>击杀掉落：无论手上是否还有书，死亡时禁书 100% 掉落，保证玩家始终有途径获取。
 */
@EventBusSubscriber(modid = MagicCloak.MODID)
public class NitwitVillagerEvents {

    /** 每个傻子村民最多可右键交互的次数。 */
    private static final int MAX_INTERACTIONS = 2;

    /** 每次交互独立获得禁书的概率。 */
    private static final float GIVE_CHANCE = 0.30f;

    /** 持久化已交互次数的 NBT 键（保存在实体 NeoForgeData 内）。 */
    private static final String KEY_INTERACTIONS = "magiccloak_nitwit_interactions";

    /** 傻子村民加入世界：主手装备一本禁书，并禁止其手上的书自然掉落。 */
    @SubscribeEvent
    public static void onEntityJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide()) {
            return;
        }
        if (!(event.getEntity() instanceof Villager villager)
                || villager.getVillagerData().getProfession() != VillagerProfession.NITWIT) {
            return;
        }
        // 仅当主手为空时发放，避免重复或覆盖已有物品
        if (villager.getItemBySlot(EquipmentSlot.MAINHAND).isEmpty()) {
            villager.setItemSlot(EquipmentSlot.MAINHAND, ForbiddenBookProto.createBook());
            villager.setDropChance(EquipmentSlot.MAINHAND, 0.0f);
        }
    }

    /** 右键傻子村民：限 2 次，每次独立 30%；命中且手上有书时把书交给玩家。 */
    @SubscribeEvent
    public static void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (event.getLevel().isClientSide() || event.getHand() != InteractionHand.MAIN_HAND) {
            return;
        }
        if (!(event.getTarget() instanceof Villager villager)
                || villager.getVillagerData().getProfession() != VillagerProfession.NITWIT) {
            return;
        }

        Player player = event.getEntity();
        int interactions = villager.getPersistentData().getInt(KEY_INTERACTIONS);
        if (interactions >= MAX_INTERACTIONS) {
            player.displayClientMessage(
                    Component.literal("他嘟囔着，已经不愿再理你了。").withStyle(ChatFormatting.GRAY), true);
            return;
        }

        // 无论本次是否给书，都消耗一次交互机会
        villager.getPersistentData().putInt(KEY_INTERACTIONS, interactions + 1);

        ItemStack heldBook = villager.getItemBySlot(EquipmentSlot.MAINHAND);
        if (villager.getRandom().nextFloat() < GIVE_CHANCE && !heldBook.isEmpty()) {
            giveBook(player, villager, heldBook);
        } else {
            player.displayClientMessage(
                    Component.literal("他只是咧着嘴，对你傻笑……").withStyle(ChatFormatting.GRAY), true);
        }
    }

    /** 击杀傻子村民：无论手上是否还有书，100% 掉落一本保底。 */
    @SubscribeEvent
    public static void onLivingDrops(LivingDropsEvent event) {
        if (!(event.getEntity() instanceof Villager villager)
                || villager.getVillagerData().getProfession() != VillagerProfession.NITWIT) {
            return;
        }

        ItemEntity drop = new ItemEntity(
                villager.level(), villager.getX(), villager.getY() + 0.5, villager.getZ(),
                ForbiddenBookProto.createBook());
        drop.setDefaultPickUpDelay();
        event.getDrops().add(drop);
    }

    /** 将村民手上的书转移给玩家，随后清空其主手。 */
    private static void giveBook(Player player, Villager villager, ItemStack heldBook) {
        ItemStack copy = heldBook.copy();
        if (!player.getInventory().add(copy)) {
            ItemEntity drop = new ItemEntity(
                    player.level(), player.getX(), player.getY(), player.getZ(), copy);
            drop.setDefaultPickUpDelay();
            player.level().addFreshEntity(drop);
        }
        villager.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
        player.displayClientMessage(
                Component.literal("他把手中的书塞到了你手里。").withStyle(ChatFormatting.DARK_PURPLE), true);
    }
}
