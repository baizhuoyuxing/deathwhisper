package com.lrpe.magiccloak.invasion;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * 系统 B「灵魂入侵」的全局状态，挂在主世界的 {@link SavedData}，全存档所有玩家共享。
 *
 * <p>承载跨存档的灵魂进度与全局状态机：
 * <ul>
 *   <li>{@link Phase#COLLECTING}（收集期）：亡灵傀儡取魂，进度累积，玩家可干预延缓；</li>
 *   <li>{@link Phase#INVASION}（入侵期）：进度达到阈值，首领复活、亡灵潮、传送门开启；</li>
 *   <li>{@link Phase#FINISHED}（终结期）：Boss 被击杀后世界恢复。</li>
 * </ul>
 *
 * <p>数据写入存档 data/ 下的 {@code magiccloak_soul_invasion.dat}，重启后经 load 恢复。
 */
public class SoulInvasionState extends SavedData {
    public static final String NAME = "magiccloak_soul_invasion";

    /** 触发入侵所需的灵魂数（GDD 第 9 节标注待标定，按需求设为 6000）。 */
    public static final int INVASION_THRESHOLD = 6000;

    /** 全局入侵状态机阶段。 */
    public enum Phase {
        COLLECTING,
        INVASION,
        FINISHED
    }

    private int soulProgress = 0;
    private Phase phase = Phase.COLLECTING;

    public static SoulInvasionState create() {
        return new SoulInvasionState();
    }

    public static SoulInvasionState load(CompoundTag tag, HolderLookup.Provider registries) {
        SoulInvasionState state = new SoulInvasionState();
        state.soulProgress = tag.getInt("soul_progress");
        state.phase = Phase.valueOf(tag.getString("phase"));
        return state;
    }

    public static final SavedData.Factory<SoulInvasionState> FACTORY =
            new SavedData.Factory<>(SoulInvasionState::create, SoulInvasionState::load);

    /** 无论从哪个维度调用，都统一挂到主世界的存储上，保证全局唯一。 */
    public static SoulInvasionState get(ServerLevel anyLevel) {
        return anyLevel.getServer().overworld().getDataStorage().computeIfAbsent(FACTORY, NAME);
    }

    public int getProgress() {
        return soulProgress;
    }

    public Phase getPhase() {
        return phase;
    }

    public boolean isCollecting() {
        return phase == Phase.COLLECTING;
    }

    public boolean isInvasion() {
        return phase == Phase.INVASION;
    }

    public boolean isFinished() {
        return phase == Phase.FINISHED;
    }

    /**
     * 增加灵魂进度。仅在收集期生效，进度封顶为阈值。
     *
     * @return {@code true} 表示本次增加使进度恰好达到阈值、状态刚从收集期进入入侵期
     */
    public boolean addSoul(int amount) {
        if (phase != Phase.COLLECTING) {
            return false;
        }
        soulProgress = Math.min(INVASION_THRESHOLD, soulProgress + amount);
        if (soulProgress >= INVASION_THRESHOLD) {
            phase = Phase.INVASION;
            setDirty();
            return true;
        }
        setDirty();
        return false;
    }

    /**
     * 削减已收集的灵魂（玩家摧毁小传送门）。仅在收集期生效，不会低于 0。
     */
    public void removeSouls(int amount) {
        if (phase != Phase.COLLECTING) {
            return;
        }
        soulProgress = Math.max(0, soulProgress - amount);
        setDirty();
    }

    /** Boss 被击杀后进入终结期。 */
    public void finish() {
        phase = Phase.FINISHED;
        setDirty();
    }

    /**
     * 开发用：从收集期直接进入入侵期（进度拉满），用于跳过漫长的自然取魂过程以验证传送门。
     * 已处于入侵/终结期时不做任何改动。
     */
    public void forceInvasion() {
        if (phase != Phase.COLLECTING) {
            return;
        }
        soulProgress = INVASION_THRESHOLD;
        phase = Phase.INVASION;
        setDirty();
    }

    /**
     * 开发用：把进度直接设到指定值（低于阈值，不会触发入侵），用于验证 HUD 进度条。
     * 只在收集期生效。
     */
    public void debugSetProgress(int value) {
        if (phase != Phase.COLLECTING) {
            return;
        }
        soulProgress = Math.max(0, Math.min(INVASION_THRESHOLD - 1, value));
        setDirty();
    }

    /**
     * 开发用：把状态机拉回收集期、进度清零。
     *
     * <p>一旦进过入侵期，{@code isCollecting()} 就恒为 false，取魂事件与 HUD 都不再工作；
     * 调试验证取魂流程前需要先回到收集期。
     */
    public void debugReset() {
        soulProgress = 0;
        phase = Phase.COLLECTING;
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("soul_progress", soulProgress);
        tag.putString("phase", phase.name());
        return tag;
    }
}
