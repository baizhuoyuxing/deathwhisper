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

    /** 已经播报过的摄魂节点档位（0=无，1=30%，2=60%，3=95%）。只增不减，读档不会重播。 */
    private int milestone = 0;

    /** 领域侧到达门的位置，每个存档第一次进入时随机选一次，之后固定。 */
    private int arrivalX = 0;
    private int arrivalZ = 0;
    private boolean arrivalChosen = false;

    /** 各节点档位对应的进度百分比。 */
    private static final int[] MILESTONE_PERCENT = {0, 30, 60, 95};

    /** 每个游戏日被动增加的灵魂数。 */
    public static final int DAILY_ACCRUAL = 100;

    /** 上一次结算日常增量的世界天数；-1 表示尚未初始化（首次进入时不补发历史）。 */
    private long lastAccruedDay = -1L;

    /** 首领是否已经在本存档生成过；每个世界只会生成一次。 */
    private boolean bossSpawned = false;

    /** 王座厅是否已经在亡灵领域落成；结构只摆一次，避免每次触发都重铺几千个方块。 */
    private boolean arenaBuilt = false;

    /**
     * 城堡台基的 y。落成时记下，之后校验城堡是否还在原位时直接读，不用再
     * 把整平区的 81 个区块全部加载一遍（那是入侵瞬间卡顿的主因之一）。
     */
    private int arenaBaseY = 0;

    /**
     * 已落成的城堡结构版本。结构资源（nbt）换了模样就递增这个数，
     * 老存档因此重建一次，之后直接认版本号跳过 —— 不再每次都去抽查方块。
     */
    private int arenaVersion = 0;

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

    /**
     * 亡灵领域「开局清扫」是否已经做过。
     *
     * <p>规则是整个存档只做一次：第一次有玩家踏进亡灵领域时，把荒原上历代死亡
     * 遗落、随手丢下的物品全部清空一次，之后不再清扫（玩家自己丢的东西要留得住）。
     */
    private boolean realmSwept = false;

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
        state.arenaBaseY = tag.getInt("arena_base_y");
        state.arenaVersion = tag.getInt("arena_version");
        state.hallTrimVersion = tag.getInt("hall_trim_version");
        state.hallRenoVersion = tag.getInt("hall_reno_version");
        state.milestone = tag.getInt("milestone");
        state.arrivalX = tag.getInt("arrival_x");
        state.arrivalZ = tag.getInt("arrival_z");
        state.arrivalChosen = tag.getBoolean("arrival_chosen");
        state.realmSwept = tag.getBoolean("realm_swept");
        // 老存档没有节点记录：按当前进度补算一次，避免读档瞬间把旧节点全部播一遍
        state.milestone = Math.max(state.milestone, state.computeMilestone());
        return state;
    }

    /** 各节点档位对应的进度门槛（如 30% → 900）。 */
    public static int milestoneProgress(int level) {
        if (level <= 0 || level >= MILESTONE_PERCENT.length) {
            return INVASION_THRESHOLD;
        }
        return INVASION_THRESHOLD * MILESTONE_PERCENT[level] / 100;
    }

    /** 当前进度已经够到的最新档位，不做记录变更。 */
    private int computeMilestone() {
        int reached = 0;
        for (int i = 1; i < MILESTONE_PERCENT.length; i++) {
            if (soulProgress >= milestoneProgress(i)) {
                reached = i;
            }
        }
        return reached;
    }

    /** 已经播报到的档位，供调试输出。 */
    public int getMilestone() {
        return milestone;
    }

    /** 是否已经选过领域侧到达门的位置。 */
    public boolean hasArrivalPoint() {
        return arrivalChosen;
    }

    /** 本存档是否已经做过亡灵领域的开局清扫。 */
    public boolean hasRealmSwept() {
        return realmSwept;
    }

    /** 标记开局清扫已完成（整个存档只会置一次）。 */
    public void markRealmSwept() {
        if (!realmSwept) {
            realmSwept = true;
            setDirty();
        }
    }

    public int getArrivalX() {
        return arrivalX;
    }

    public int getArrivalZ() {
        return arrivalZ;
    }

    /** 记录领域侧到达门的位置；每个存档只在第一次建门时调用一次。 */
    public void setArrivalPoint(int x, int z) {
        arrivalX = x;
        arrivalZ = z;
        arrivalChosen = true;
        setDirty();
    }

    /** 开发用：清掉到达点记录，下次建门重新随机一处。 */
    public void clearArrivalPoint() {
        arrivalChosen = false;
        setDirty();
    }

    /**
     * 检查进度是否跨过了新的节点档位。
     *
     * @return 新跨过的档位（1/2/3），没有新节点时返回 0
     */
    public int advanceMilestone() {
        int reached = computeMilestone();
        if (reached > milestone) {
            milestone = reached;
            setDirty();
            return reached;
        }
        return 0;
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

    /** 城堡台基 y（0=老存档没记录）。 */
    public int getArenaBaseY() {
        return arenaBaseY;
    }

    /** 落成时记下台基高度，之后校验城堡是否在原地就不用重新加载整平区。 */
    public void setArenaBaseY(int y) {
        this.arenaBaseY = y;
        setDirty();
    }

    /** 已落成的城堡结构版本（0=老存档没记录）。 */
    public int getArenaVersion() {
        return arenaVersion;
    }

    /** 结构版本，nbt 换模样时由 {@code ArenaBuilder} 写新值。 */
    public void setArenaVersion(int v) {
        this.arenaVersion = v;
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
        arenaBaseY = 0;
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
        milestone = MILESTONE_PERCENT.length - 1;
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
        milestone = 0;
        arrivalChosen = false;
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putInt("soul_progress", soulProgress);
        tag.putString("phase", phase.name());
        tag.putLong("last_accrued_day", lastAccruedDay);
        tag.putBoolean("boss_spawned", bossSpawned);
        tag.putBoolean("arena_built", arenaBuilt);
        tag.putInt("arena_base_y", arenaBaseY);
        tag.putInt("arena_version", arenaVersion);
        tag.putInt("hall_trim_version", hallTrimVersion);
        tag.putInt("hall_reno_version", hallRenoVersion);
        tag.putInt("milestone", milestone);
        tag.putInt("arrival_x", arrivalX);
        tag.putInt("arrival_z", arrivalZ);
        tag.putBoolean("arrival_chosen", arrivalChosen);
        tag.putBoolean("realm_swept", realmSwept);
        return tag;
    }
}
