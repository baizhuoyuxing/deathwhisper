package com.lrpe.deathwhisper.proto;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * 阶段 0 验证：挂在主世界的全局持久化数据。
 *
 * <p>通过 {@code server.overworld().getDataStorage().computeIfAbsent(FACTORY, NAME)} 获取，
 * 数据写入存档 data/ 下的 {@code <NAME>.dat}；字段改动后调用 {@link #setDirty()}，
 * 世界保存时由 {@link #save(CompoundTag, HolderLookup.Provider)} 落盘，重启后经 load 恢复。
 *
 * <p>字段覆盖 int / String / boolean / long 四种 NBT 类型，验证多种数据均可持久化。
 */
public class ProtoSavedData extends SavedData {
    public static final String NAME = "deathwhisper_proto_data";

    public int counter = 0;
    public String lastActor = "";
    public boolean odd = false;
    public long lastTick = 0L;

    public static ProtoSavedData create() {
        return new ProtoSavedData();
    }

    public static ProtoSavedData load(CompoundTag tag, HolderLookup.Provider registries) {
        ProtoSavedData data = new ProtoSavedData();
        data.counter = tag.getInt("counter");
        data.lastActor = tag.getString("lastActor");
        data.odd = tag.getBoolean("odd");
        data.lastTick = tag.getLong("lastTick");
        return data;
    }

    public static final SavedData.Factory<ProtoSavedData> FACTORY =
            new SavedData.Factory<>(ProtoSavedData::create, ProtoSavedData::load);

    /** 无论从哪个维度调用，都统一挂到主世界的存储上，保证全局唯一。 */
    public static ProtoSavedData get(ServerLevel anyLevel) {
        return anyLevel.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    /** 记录一次交互并标记需要保存。 */
    public void recordInteraction(String actor, long gameTime) {
        this.counter++;
        this.lastActor = actor;
        this.odd = (this.counter % 2 != 0);
        this.lastTick = gameTime;
        this.setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("counter", this.counter);
        tag.putString("lastActor", this.lastActor);
        tag.putBoolean("odd", this.odd);
        tag.putLong("lastTick", this.lastTick);
        return tag;
    }
}
