package com.lrpe.deathwhisper.story;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * 模组全局剧情状态，挂在主世界的 {@link SavedData}，全存档所有玩家共享。
 *
 * <p>当前承载「流程是否开启」开关：玩家首次右键打开《亡语残卷》时调用
 * {@link #start()} 开启；开启前阶段 2 的亡灵傀儡生成、灵魂入侵等流程一律不启动。
 *
 * <p>数据写入存档 data/ 下的 {@code deathwhisper_story_state.dat}，重启后经 load 恢复。
 */
public class StoryState extends SavedData {
    public static final String NAME = "deathwhisper_story_state";

    private boolean storyStarted = false;

    public static StoryState create() {
        return new StoryState();
    }

    public static StoryState load(CompoundTag tag, HolderLookup.Provider registries) {
        StoryState state = new StoryState();
        state.storyStarted = tag.getBoolean("story_started");
        return state;
    }

    public static final SavedData.Factory<StoryState> FACTORY =
            new SavedData.Factory<>(StoryState::create, StoryState::load);

    /** 无论从哪个维度调用，都统一挂到主世界的存储上，保证全局唯一。 */
    public static StoryState get(ServerLevel anyLevel) {
        return anyLevel.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    public boolean isStarted() {
        return storyStarted;
    }

    /**
     * 开启模组流程。仅在首次调用时真正生效并返回 {@code true}（用于提示/音效）；
     * 已开启后再次调用返回 {@code false}，不重复触发。
     */
    public boolean start() {
        if (this.storyStarted) {
            return false;
        }
        this.storyStarted = true;
        this.setDirty();
        return true;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putBoolean("story_started", this.storyStarted);
        return tag;
    }
}

