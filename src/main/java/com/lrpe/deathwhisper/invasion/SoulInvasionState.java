package com.lrpe.deathwhisper.invasion;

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
 * <p>数据写入存档 data/ 下的 {@code deathwhisper_soul_invasion.dat}，重启后经 load 恢复。
 */
public class SoulInvasionState extends SavedData {
    public static final String NAME = "deathwhisper_soul_invasion";

    /** 触发入侵所需的灵魂数（按需求标定为 3000）。 */
    public static final int INVASION_THRESHOLD = 3000;

    /** 全局入侵状态机阶段。 */
    public enum Phase {
        COLLECTING,
        INVASION,
        FINISHED
    }

    private int soulProgress = 0;
    private Phase phase = Phase.COLLECTING;

    /** 每个游戏日被动增加的灵魂数。 */
    public static final int DAILY_ACCRUAL = 100;

    /** 上一次结算日常增量的世界天数；-1 表示尚未初始化（首次进入时不补发历史）。 */
    private long lastAccruedDay = -1L;

    /** 首领是否已经在本存档生成过；每个世界只会生成一次。 */
    private boolean bossSpawned = false;

    /** 王座厅是否已经在亡灵领域落成；结构只摆一次，避免每次触发都重铺几千个方块。 */
    private boolean arenaBuilt = false;

    /**
     * 王座厅柱网精简版本：0=仍是原始 3×3 粗柱；{@code >=1} 表示已执行过
     * {@link HallPillarTrim} 的对应版本。调整柱网规则后递增版本即可对老存档重跑。
     */
    private int hallTrimVersion = 0;

    /**
     * 王座厅「金碧辉煌」装修版本：0=原始黑石沙厅；{@code >=1} 已执行
     * {@link HallRenovation} 的对应版本（拆门垛、金道红毯、包金、暖光等）。
     */
    private int hallRenoVersion = 0;

    public static SoulInvasionState create() {
        return new SoulInvasionState();
    }

    public static SoulInvasionState load(CompoundTag tag, HolderLookup.Provider registries) {
        SoulInvasionState state = new SoulInvasionState();
        state.soulProgress = tag.getInt("soul_progress");
        state.phase = Phase.valueOf(tag.getString("phase"));
        state.lastAccruedDay = tag.contains("last_accrued_day") ? tag.getLong("last_accrued_day") : -1L;
        state.bossSpawned = tag.getBoolean("boss_spawned");
        state.arenaBuilt = tag.getBoolean("arena_built");
        state.hallTrimVersion = tag.getInt("hall_trim_version");
        state.hallRenoVersion = tag.getInt("hall_reno_version");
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

    /** 王座厅是否已经落成。 */
    public boolean isArenaBuilt() {
        return arenaBuilt;
    }

    /** 标记王座厅已建好，之后不再重复摆放。 */
    public void markArenaBuilt() {
        arenaBuilt = true;
        setDirty();
    }

    /** 王座厅柱网精简版本（0=未精简）。 */
    public int getHallTrimVersion() {
        return hallTrimVersion;
    }

    /** 记录柱网精简已执行到的版本。 */
    public void setHallTrimVersion(int version) {
        this.hallTrimVersion = version;
        setDirty();
    }

    /** 王座厅装修版本（0=未装修）。 */
    public int getHallRenoVersion() {
        return hallRenoVersion;
    }

    /** 记录王座厅装修已执行到的版本。 */
    public void setHallRenoVersion(int version) {
        this.hallRenoVersion = version;
        setDirty();
    }

    /** 开发用：把「已建好」标记清掉，下次触发生成入口时会重铺一遍。 */
    public void debugResetArena() {
        arenaBuilt = false;
        setDirty();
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

    /** 首领是否已经生成过（每个存档只允许一次）。 */
    public boolean isBossSpawned() {
        return bossSpawned;
    }

    /** 标记首领已生成，写入存档；重复调用无副作用。 */
    public void markBossSpawned() {
        if (!bossSpawned) {
            bossSpawned = true;
            setDirty();
        }
    }

    /**
     * 结算「每过一个游戏日被动 +{@link #DAILY_ACCRUAL} 灵魂」。
     *
     * <p>由 {@link SoulDailyAccrual} 每 tick 调用，传入当前世界天数（{@code dayTime / 24000}）。
     * 掉帧、服务器卡顿或长时间离线导致一次跨越多天时，按天数差额一次性补齐。
     * 首次调用只记录基准天数、不补发历史；时间被调回（天数倒退）时不做任何事。
     * 只在收集期增加进度，且达到阈值会触发入侵。
     *
     * @return {@code true} 表示本次结算让状态刚从收集期跨进入侵期（调用方据此触发出生流程）
     */
    public boolean accrueDailySouls(long currentDay) {
        if (lastAccruedDay < 0L) {
            lastAccruedDay = currentDay;
            setDirty();
            return false;
        }
        if (currentDay <= lastAccruedDay) {
            return false;
        }
        long days = currentDay - lastAccruedDay;
        lastAccruedDay = currentDay;
        boolean crossed = false;
        if (phase == Phase.COLLECTING) {
            long add = days * (long) DAILY_ACCRUAL;
            crossed = addSoul((int) Math.min(Integer.MAX_VALUE, add));
        }
        setDirty();
        return crossed;
    }

    /** 当前记录的日常结算基准天数，供调试输出。 */
    public long getLastAccruedDay() {
        return lastAccruedDay;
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
        tag.putLong("last_accrued_day", lastAccruedDay);
        tag.putBoolean("boss_spawned", bossSpawned);
        tag.putBoolean("arena_built", arenaBuilt);
        tag.putInt("hall_trim_version", hallTrimVersion);
        tag.putInt("hall_reno_version", hallRenoVersion);
        return tag;
    }
}
