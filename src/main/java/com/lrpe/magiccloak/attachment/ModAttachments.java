package com.lrpe.magiccloak.attachment;

import com.lrpe.magiccloak.MagicCloak;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.HashSet;
import java.util.Set;

/**
 * 运行时（非持久化）附件注册。
 * 记录实体上一 tick 由魔法披风提供的增益 id 集合，用于检测增益被取下并移除。
 */
public class ModAttachments {
    public static final DeferredRegister<AttachmentType<?>> ATTACHMENTS =
            DeferredRegister.create(net.neoforged.neoforge.registries.NeoForgeRegistries.Keys.ATTACHMENT_TYPES,
                    MagicCloak.MODID);

    /** 上一 tick 披风增益 id 集合；默认空集合，无需存档，重启后由 tick 逻辑快速重建。 */
    public static final AttachmentType<Set<ResourceLocation>> ACTIVE_CLOAK_EFFECTS =
            AttachmentType.<Set<ResourceLocation>>builder(() -> new HashSet<>()).build();

    static {
        ATTACHMENTS.register("active_cloak_effects", () -> ACTIVE_CLOAK_EFFECTS);
    }
}
