package com.lrpe.magiccloak.proto;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.core.ElementCore;
import com.lrpe.magiccloak.gear.BrokenHilt;
import com.lrpe.magiccloak.gear.KingSlayerSword;
import com.lrpe.magiccloak.gear.QuadCondensationSword;
import com.lrpe.magiccloak.gear.SoulFireArrowItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 阶段 0 技术验证用物品注册。与正式代码隔离，验证通过后再决定保留/迁移。
 */
public class ProtoItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MagicCloak.MODID);

    /** 验证：自定义物品承载多页成书（WrittenBookContent）并手动打开翻页界面。 */
    public static final DeferredItem<ForbiddenBookProto> FORBIDDEN_BOOK =
            ITEMS.registerItem("forbidden_book_proto", ForbiddenBookProto::new, new Item.Properties());

    /** 验证：右键操作主世界全局 SavedData 并回显字段。 */
    public static final DeferredItem<DataTesterProto> DATA_TESTER =
            ITEMS.registerItem("data_tester_proto", DataTesterProto::new, new Item.Properties());

    /** 验证：右键在主世界与自定义维度亡灵领域原型之间往返传送。 */
    public static final DeferredItem<DimensionTesterProto> DIMENSION_TESTER =
            ITEMS.registerItem("dimension_tester_proto", DimensionTesterProto::new, new Item.Properties());

    /** 风险4 验证：代表唯一能伤害 Boss 的四凝之剑（诛王剑标记物品）。 */
    public static final DeferredItem<SlayerSwordProto> SLAYER_SWORD =
            ITEMS.registerItem("slayer_sword_proto", SlayerSwordProto::new, new Item.Properties());

    /** 亡灵法师（最终 Boss）刷怪蛋：深紫底色 + 胸口青核高光。 */
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> NECROMANCER_EGG =
            ITEMS.register("necromancer_egg", () -> new net.minecraft.world.item.SpawnEggItem(
                    ProtoEntities.NECROMANCER.get(), 0x3A2B52, 0x35D8C0, new Item.Properties()));

    /** 阶段 2 系统 B：亡灵傀儡的刷怪蛋，暗紫底 + 冷白高光。 */
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> UNDEAD_PUPPET_EGG =
            ITEMS.register("undead_puppet_egg", () -> new net.minecraft.world.item.SpawnEggItem(
                    ProtoEntities.UNDEAD_PUPPET.get(), 0x2A2130, 0x9AA7B8, new Item.Properties()));

    /** 游魂射手刷怪蛋：暗蓝灰底 + 青色魂光。 */
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> WRAITH_ARCHER_EGG =
            ITEMS.register("wraith_archer_egg", () -> new net.minecraft.world.item.SpawnEggItem(
                    ProtoEntities.WRAITH_ARCHER.get(), 0x34384E, 0x5EE1D2, new Item.Properties()));

    /** 黑铠殓骸刷怪蛋：黑铁底 + 暗红高光。 */
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> BLACKGUARD_TITAN_EGG =
            ITEMS.register("blackguard_titan_egg", () -> new net.minecraft.world.item.SpawnEggItem(
                    ProtoEntities.BLACKGUARD_TITAN.get(), 0x26292F, 0x782828, new Item.Properties()));

    /** 阶段 3 系统 C：风之核心（掠夺者前哨站）。 */
    public static final DeferredItem<ElementCore> WIND_CORE =
            ITEMS.registerItem("wind_core", props -> new ElementCore(ElementCore.ElementType.WIND, props), new Item.Properties());

    /** 阶段 3 系统 C：林之核心（丛林神庙）。 */
    public static final DeferredItem<ElementCore> FOREST_CORE =
            ITEMS.registerItem("forest_core", props -> new ElementCore(ElementCore.ElementType.FOREST, props), new Item.Properties());

    /** 阶段 3 系统 C：火之核心（废弃矿井）。 */
    public static final DeferredItem<ElementCore> FIRE_CORE =
            ITEMS.registerItem("fire_core", props -> new ElementCore(ElementCore.ElementType.FIRE, props), new Item.Properties());

    /** 阶段 3 系统 C：山之核心（远古城市）。 */
    public static final DeferredItem<ElementCore> MOUNTAIN_CORE =
            ITEMS.registerItem("mountain_core", props -> new ElementCore(ElementCore.ElementType.MOUNTAIN, props), new Item.Properties());

    /** 阶段 3 系统 C：破碎剑柄（四个下界合金锭合成，铸剑基础部件）。 */
    public static final DeferredItem<BrokenHilt> BROKEN_HILT =
            ITEMS.registerItem("broken_hilt", BrokenHilt::new, new Item.Properties());

    /** 阶段 3 系统 C：四凝之剑（终极武器，铸剑工艺站铸造）。 */
    public static final DeferredItem<QuadCondensationSword> QUAD_SWORD =
            ITEMS.registerItem("quad_condensation_sword", QuadCondensationSword::new, new Item.Properties());

    /** 阶段 6 结局：诛王剑，斩杀亡灵法师后从其身上掉落。 */
    public static final DeferredItem<KingSlayerSword> KING_SLAYER_SWORD =
            ITEMS.registerItem("king_slayer_sword", KingSlayerSword::new, new Item.Properties());

    /**
     * 游魂射手的掉落物：游魂之火。
     *
     * <p>必掉（100%），数量按 1 / 2 / 3 个以 40 / 40 / 20 的权重分布，
     * 见 {@code data/magiccloak/loot_table/entities/wraith_archer.json}。
     */
    public static final DeferredItem<Item> SOUL_FLAME =
            ITEMS.registerItem("soul_flame", Item::new, new Item.Properties());

    /**
     * 游魂箭：游魂之火 + 普通箭合成，命中生物附加「魂火」。
     *
     * <p>移速 -30%、生命恢复减半，见 {@link SoulFireArrowItem} 与
     * {@code com.lrpe.magiccloak.effect.SoulFireEffect}。
     */
    public static final DeferredItem<SoulFireArrowItem> SOUL_FIRE_ARROW =
            ITEMS.registerItem("soul_fire_arrow", SoulFireArrowItem::new, new Item.Properties());
}
