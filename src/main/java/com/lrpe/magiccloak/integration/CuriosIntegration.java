package com.lrpe.magiccloak.integration;

import com.lrpe.magiccloak.registry.ModItems;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.CuriosCapability;
import top.theillusivec4.curios.api.type.inventory.IDynamicStackHandler;

import java.util.function.Consumer;

/**
 * Curios 集成：本类是模组中唯一直接引用 Curios API 的地方。
 *
 * <p>Curios 是可选依赖。所有调用方都必须先用
 * {@code ModList.get().isLoaded("curios")} 守卫，再调用本类的静态方法；
 * Curios 缺失时本类不会被类加载，因此对 Curios 类型的引用不会触发
 * {@link NoClassDefFoundError}。
 *
 * <p>接口不向调用方暴露任何 Curios 类型，背槽物品以原版 {@link ItemStack} 形式回调。
 */
public final class CuriosIntegration {
    private CuriosIntegration() {
    }

    /** 注册披风（定制 + 通用）的 Curios 物品能力。 */
    public static void registerCapabilities(RegisterCapabilitiesEvent event) {
        event.registerItem(
                CuriosCapability.ITEM,
                (stack, context) -> new MagicCloakCurio(stack),
                ModItems.MAGIC_CLOAK.get(),
                ModItems.GENERIC_MAGIC_CLOAK.get()
        );
    }

    /**
     * 遍历 Curios 背部槽中的每个物品堆（空槽也可能回调，由调用方自行判空）。
     */
    public static void forEachBackStack(LivingEntity living, Consumer<ItemStack> consumer) {
        CuriosApi.getCuriosInventory(living)
                .flatMap(handler -> handler.getStacksHandler("back"))
                .ifPresent(backHandler -> {
                    IDynamicStackHandler stacks = backHandler.getStacks();
                    for (int i = 0; i < stacks.getSlots(); i++) {
                        consumer.accept(stacks.getStackInSlot(i));
                    }
                });
    }
}
