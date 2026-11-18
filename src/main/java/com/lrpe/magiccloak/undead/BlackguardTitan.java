package com.lrpe.magiccloak.undead;

import com.lrpe.magiccloak.invasion.LegionAlliance;
import com.lrpe.magiccloak.invasion.LegionGoals;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * 精英怪「黑铠殓骸」：铁傀儡式粗壮重甲亡灵，高血量、厚甲、高击退抗性的近战坦克。
 *
 * <p>移动缓慢但几乎不被击退，近战重击伤害高；体型明显大于普通怪。本阶段只做实体与
 * 刷怪蛋，不接入自然生成。
 */
public class BlackguardTitan extends Monster {

    public BlackguardTitan(EntityType<? extends BlackguardTitan> type, Level level) {
        super(type, level);
    }

    /** 黑铠殓骸属性：厚血、重甲与韧性、高击退抗性、慢移速、重击。 */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 80.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.ATTACK_DAMAGE, 10.0)
                .add(Attributes.ARMOR, 12.0)
                .add(Attributes.ARMOR_TOUGHNESS, 8.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 28.0);
    }

    /** 击杀奖励经验：固定 6 点。{@code getExperienceReward} 为 final，只能覆盖底层。 */
    @Override
    protected int getBaseExperienceReward() {
        return 6;
    }

    /**
     * 挥击动作时长：原版 6 tick（0.3 秒）太快，撑不起「举锤蓄力再砸」。
     * 拉长到 20 tick（1 秒），正好与 {@code MeleeAttackGoal} 默认的 20 tick 冷却对齐，
     * 模型里的三段动作（慢举 → 急砸 → 回位）才能完整播完。
     */
    @Override
    public int getCurrentSwingDuration() {
        return 20;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.6));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));

        // 与亡灵傀儡、游魂射手绑定同一套攻击目标 AI（猎杀任意活体，排除同军团）
        LegionGoals.addLegionTargets(this, this.targetSelector);
    }

    /** 不攻击同阵营盟友（亡灵傀儡、游魂射手），被误伤也不还手。 */
    @Override
    public boolean canAttack(LivingEntity target) {
        return !LegionAlliance.isLegionAlly(this, target) && super.canAttack(target);
    }
}
