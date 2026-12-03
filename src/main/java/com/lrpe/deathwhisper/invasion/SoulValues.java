package com.lrpe.deathwhisper.invasion;

import net.minecraft.world.entity.LivingEntity;

/**
 * 取魂价值的统一口径：普通生物 1 点，大型生物 10 点。
 *
 * <p>「大型生物」按碰撞箱判定（宽 ≥ 1.2 格或高 ≥ 2.0 格）：劫掠兽、铁傀儡、末影人、
 * 各类 Boss、马/骆驼这类坐骑算大型；玩家（0.6×1.8）、村民、牛羊猪鸡都不算。
 *
 * <p>傀儡与骸骨翼龙的引导都用这里的结果，避免两套实体给出不同的进度。
 */
public final class SoulValues {

    /** 判定为大型的最小宽度（格）。 */
    private static final double LARGE_WIDTH = 1.2;

    /** 判定为大型的最小高度（格）。 */
    private static final double LARGE_HEIGHT = 2.0;

    /** 普通猎物一次引导推进的灵魂点数。 */
    public static final int NORMAL = 1;

    /** 大型猎物一次引导推进的灵魂点数。 */
    public static final int LARGE = 10;

    private SoulValues() {
    }

    /** 是否为大型生物。 */
    public static boolean isLarge(LivingEntity entity) {
        return entity.getBbWidth() >= LARGE_WIDTH || entity.getBbHeight() >= LARGE_HEIGHT;
    }

    /** 该猎物死亡后一次引导能推进的灵魂点数。 */
    public static int forVictim(LivingEntity victim) {
        return isLarge(victim) ? LARGE : NORMAL;
    }
}
