package com.lrpe.magiccloak.mixin;

import com.mojang.logging.LogUtils;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 诊断 Mixin：对比同步包槽名与 slotManager key，定位 getSlot 匹配失败原因。
 */
@Mixin(targets = "top.theillusivec4.curios.common.data.CuriosEntityManager", remap = false)
public class CuriosEntityManagerMixin {

    @Inject(method = "applySyncPacket", at = @At("HEAD"))
    private static void magiccloak$head(ListTag tag, CallbackInfo ci) {
        try {
            Class<?> smClass = Class.forName("top.theillusivec4.curios.common.data.CuriosSlotManager");
            Object sm = smClass.getDeclaredField("CLIENT").get(null);
            Field slotsField = smClass.getDeclaredField("slots");
            slotsField.setAccessible(true);
            Map<?, ?> smSlots = (Map<?, ?>) slotsField.get(sm);

            for (Tag entityTag : tag) {
                CompoundTag ct = (CompoundTag) entityTag;
                String entity = ct.getString("Entity");
                ListTag slotList = ct.getList("Slots", 8);
                List<String> names = new ArrayList<>();
                for (Tag t : slotList) {
                    names.add(((StringTag) t).getAsString());
                }
                LogUtils.getLogger().info(
                        "[CloakMixin] entity={} packetSlots={} slotManagerKeys={}",
                        entity, names, smSlots.keySet());
                for (String name : names) {
                    Object exact = smSlots.get(name);
                    LogUtils.getLogger().info(
                            "[CloakMixin] getSlot '{}' -> {} (len={})",
                            name, exact != null ? "HIT" : "MISS", name.length());
                }
            }
        } catch (Exception e) {
            LogUtils.getLogger().error("[CloakMixin] reflect failed", e);
        }
    }
}
