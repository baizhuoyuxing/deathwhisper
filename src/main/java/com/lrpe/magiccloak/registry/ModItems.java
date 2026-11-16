package com.lrpe.magiccloak.registry;

import com.lrpe.magiccloak.MagicCloak;
import com.lrpe.magiccloak.item.GenericMagicCloakItem;
import com.lrpe.magiccloak.item.GenericMagicStoneItem;
import com.lrpe.magiccloak.item.MagicCloakItem;
import com.lrpe.magiccloak.item.MagicStoneItem;
import com.lrpe.magiccloak.item.SoulCoreItem;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * 模组物品注册：定制魔石 / 披风（原版 12 增益，预烘焙纹理），
 * 以及通用魔石 / 披风（兼容任意模组有益药水，动态着色）。
 */
public class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(MagicCloak.MODID);

    /** 定制魔石：增益药水 + 石头合成，矿石原石决定能量等级。 */
    public static final DeferredItem<MagicStoneItem> MAGIC_STONE =
            ITEMS.registerItem("magic_stone", MagicStoneItem::new, new Item.Properties());

    /** 定制魔法披风：定制魔石 + 羊毛合成，Curios 背部饰品。 */
    public static final DeferredItem<MagicCloakItem> MAGIC_CLOAK =
            ITEMS.registerItem("magic_cloak", MagicCloakItem::new, new Item.Properties());

    /** 通用魔石：承载任意模组有益药水，ItemColor 动态着色。 */
    public static final DeferredItem<GenericMagicStoneItem> GENERIC_MAGIC_STONE =
            ITEMS.registerItem("generic_magic_stone", GenericMagicStoneItem::new, new Item.Properties());

    /** 通用披风：通用魔石 + 羊毛合成，动态着色。 */
    public static final DeferredItem<GenericMagicCloakItem> GENERIC_MAGIC_CLOAK =
            ITEMS.registerItem("generic_magic_cloak", GenericMagicCloakItem::new, new Item.Properties());

    /** 风灵核心：魔石材料，使披风效果等级 +1。前哨站箱子专属。 */
    public static final DeferredItem<SoulCoreItem> WIND_CORE =
            ITEMS.registerItem("wind_core", (props) -> new SoulCoreItem(props, "wind"),
                    new Item.Properties());

    /** 林灵核心：魔石材料，赋予二段跳。前哨站箱子专属。 */
    public static final DeferredItem<SoulCoreItem> FOREST_CORE =
            ITEMS.registerItem("forest_core", (props) -> new SoulCoreItem(props, "forest"),
                    new Item.Properties());

    /** 火灵核心：魔石材料，攻击附带火焰附加。前哨站箱子专属。 */
    public static final DeferredItem<SoulCoreItem> FIRE_CORE =
            ITEMS.registerItem("fire_core", (props) -> new SoulCoreItem(props, "fire"),
                    new Item.Properties());

    /** 山灵核心：魔石材料，增加击退抗性。前哨站箱子专属。 */
    public static final DeferredItem<SoulCoreItem> MOUNTAIN_CORE =
            ITEMS.registerItem("mountain_core", (props) -> new SoulCoreItem(props, "mountain"),
                    new Item.Properties());
}
