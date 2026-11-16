package com.lrpe.magiccloak.event;

import com.lrpe.magiccloak.attachment.ModAttachments;
import com.lrpe.magiccloak.component.CloakBuff;
import com.lrpe.magiccloak.integration.CuriosIntegration;
import com.lrpe.magiccloak.registry.ModDataComponents;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.fml.ModList;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.tick.EntityTickEvent;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * 统一处理披风增益：同时覆盖原版胸甲槽与 Curios 背部槽（Curios 可选）。
 * 每个服务端 tick 收集当前所有披风增益，施加/刷新仍存在的增益，移除已被取下的增益。
 * 同一增益在多个来源出现时取最高等级，且任一来源仍提供则不会被移除。
 */
public final class CloakEffectHandler {
    /** 每次刷新给予的效果持续时间（tick），10 秒。 */
    private static final int BUFF_DURATION = 200;
    /** 现有效果剩余时间低于该值（tick）时刷新，避免中断与每 tick 重建。 */
    private static final int REFRESH_THRESHOLD = 40;

    private CloakEffectHandler() {
    }

    public static void onEntityTick(EntityTickEvent.Post event) {
        Entity entity = event.getEntity();
        if (entity.level().isClientSide || !(entity instanceof LivingEntity living)) {
            return;
        }

        // 当前 tick 的披风增益：增益 id -> 数据（Holder 与最高等级）
        Map<ResourceLocation, CloakEntry> current = new HashMap<>();

        // 1. 原版胸甲槽
        collect(living.getItemBySlot(EquipmentSlot.CHEST), current);

        // 2. Curios 背部槽（仅在 Curios 加载时）
        if (ModList.get().isLoaded("curios")) {
            CuriosIntegration.forEachBackStack(living, stack -> collect(stack, current));
        }

        Set<ResourceLocation> previous = living.getData(ModAttachments.ACTIVE_CLOAK_EFFECTS);

        // 施加/刷新当前增益
        for (CloakEntry entry : current.values()) {
            MobEffectInstance active = living.getEffect(entry.holder);
            if (active == null || active.getDuration() < REFRESH_THRESHOLD) {
                living.addEffect(new MobEffectInstance(
                        entry.holder,
                        BUFF_DURATION,
                        entry.level - 1,
                        false,
                        false,
                        true
                ));
            }
        }

        // 移除上一 tick 存在、当前已无来源的增益
        for (ResourceLocation id : previous) {
            if (!current.containsKey(id)) {
                Optional<Holder.Reference<MobEffect>> ref = BuiltInRegistries.MOB_EFFECT.getHolder(id);
                ref.ifPresent(living::removeEffect);
            }
        }

        // 记录当前 tick 的增益集合，供下一 tick 对比
        living.setData(ModAttachments.ACTIVE_CLOAK_EFFECTS, new HashSet<>(current.keySet()));
    }

    /**
     * 从一个披风物品堆读取增益并合并到当前集合；同增益取最高等级。
     */
    private static void collect(ItemStack stack, Map<ResourceLocation, CloakEntry> current) {
        if (stack == null || stack.isEmpty()) {
            return;
        }
        CloakBuff buff = stack.get(ModDataComponents.CLOAK_BUFF.get());
        if (buff == null) {
            return;
        }
        ResourceLocation id = BuiltInRegistries.MOB_EFFECT.getKey(buff.effect().value());
        CloakEntry existing = current.get(id);
        if (existing == null || buff.level() > existing.level) {
            current.put(id, new CloakEntry(buff.effect(), buff.level()));
        }
    }

    /** 内部数据：增益 Holder 与等级。 */
    private record CloakEntry(Holder<MobEffect> holder, int level) {
    }
}
