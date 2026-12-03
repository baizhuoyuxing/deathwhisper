package com.lrpe.deathwhisper.core;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/**
 * 四法师元魂核心：风、林、火、山四种元素之一。
 *
 * <p>四个核心为铸剑工艺站铸造四凝之剑的关键材料，分散在主世界不同难度结构的宝箱中。
 * 用同一物品类承载，通过 {@link ElementType} 区分元素，便于四凝之剑与后续逻辑统一识别。
 */
public class ElementCore extends Item {
    /** 四元素类型，命名与 GDD 风林火山对应。 */
    public enum ElementType {
        WIND("wind"),
        FOREST("forest"),
        FIRE("fire"),
        MOUNTAIN("mountain");

        private final String id;

        ElementType(String id) {
            this.id = id;
        }

        /** 注册名/资源路径片段。 */
        public String id() {
            return id;
        }
    }

    private final ElementType elementType;

    public ElementCore(ElementType elementType, Properties properties) {
        super(properties);
        this.elementType = elementType;
    }

    public ElementType getElementType() {
        return elementType;
    }

    /** 每个核心承载一段元素法师的残魂之语，灰色斜体；留空的键不再占位。 */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        String base = "item.deathwhisper." + elementType.id() + "_core.story.";
        for (int i = 1; i <= 3; i++) {
            Component line = Component.translatable(base + i)
                    .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC);
            if (!line.getString().isBlank()) {
                tooltip.add(line);
            }
        }
    }
}
