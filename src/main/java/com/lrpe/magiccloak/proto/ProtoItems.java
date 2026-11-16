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
}
