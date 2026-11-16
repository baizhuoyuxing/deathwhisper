package com.lrpe.magiccloak.proto;

import com.lrpe.magiccloak.MagicCloak;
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

    /** 风险4 验证：免疫 Boss 的刷怪蛋，用于游戏内生成测试实体。 */
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> IMMUNE_BOSS_EGG =
            ITEMS.register("immune_boss_egg_proto", () -> new net.minecraft.world.item.SpawnEggItem(
                    ProtoEntities.IMMUNE_BOSS.get(), 0x355E3B, 0x8FBF8F, new Item.Properties()));

    /** 阶段 2 系统 B：亡灵傀儡的刷怪蛋，暗紫底 + 冷白高光。 */
    public static final DeferredItem<net.minecraft.world.item.SpawnEggItem> UNDEAD_PUPPET_EGG =
            ITEMS.register("undead_puppet_egg", () -> new net.minecraft.world.item.SpawnEggItem(
                    ProtoEntities.UNDEAD_PUPPET.get(), 0x2A2130, 0x9AA7B8, new Item.Properties()));
}
