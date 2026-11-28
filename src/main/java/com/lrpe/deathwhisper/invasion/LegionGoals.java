package com.lrpe.deathwhisper.invasion;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.goal.GoalSelector;

/**
 * 入侵军团（亡语阵营）统一攻击目标 AI。
 *
 * <p>亡灵傀儡、游魂射手、黑铠殓骸共用这一份目标绑定：三者都猎杀附近任意活体，
 * 唯独把同军团成员（{@link LegionAlliance#isLegionAlly}）排除在外。
 * 统一到此处后，调整索敌范围、搜索间隔或过滤条件只需改这一处，三只怪自动同步，
 * 不会再出现「傀儡一套、另外两只另一套」的漂移。
 *
 * <p>每只怪自身仍保留符合其定位的行动层（傀儡/黑铠近战、射手远程射击），
 * 本方法只负责「谁是敌人」。
 */
public final class LegionGoals {

    private LegionGoals() {
    }

    /** 索敌搜索间隔（tick）：与傀儡原有配置保持一致。 */
    private static final int SEARCH_INTERVAL = 10;

    /**
     * 为一只军团怪注册统一目标选择器。
     *
     * @param mob            实体自身，用于锁定目标与判定同阵营
     * @param targetSelector 该实体的目标选择器（由调用方在类内部传入，避免跨包访问限制）
     */
    public static void addLegionTargets(PathfinderMob mob, GoalSelector targetSelector) {
        // 被任意生物攻击后反击；军团成员由 canAttack 兜底拦在同阵营之外
        targetSelector.addGoal(0, new HurtByTargetGoal(mob));
        // 主动猎杀附近任意活体，但排除同军团盟友
        TargetGoal hunt = new NearestAttackableTargetGoal<>(
                mob, LivingEntity.class, SEARCH_INTERVAL, true, false,
                target -> !LegionAlliance.isLegionAlly(mob, target));
        targetSelector.addGoal(1, hunt);
    }
}
