package com.lrpe.magiccloak.undead;

import com.lrpe.magiccloak.invasion.LegionAlliance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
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
                .add(Attributes.MAX_HEALTH, 65.0)
                .add(Attributes.MOVEMENT_SPEED, 0.22)
                .add(Attributes.ATTACK_DAMAGE, 10.0)
                .add(Attributes.ARMOR, 12.0)
                .add(Attributes.ARMOR_TOUGHNESS, 8.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.8)
                .add(Attributes.FOLLOW_RANGE, 28.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.6));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 12.0F));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        // 与亡灵傀儡一致：猎杀附近任意生物，但同军团（傀儡/射手/自身）一律排除
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(
                this, LivingEntity.class, 10, true, false,
                target -> !LegionAlliance.isLegionAlly(this, target)));
    }

    /** 不攻击同阵营盟友（亡灵傀儡、游魂射手），被误伤也不还手。 */
    @Override
    public boolean canAttack(LivingEntity target) {
        return !LegionAlliance.isLegionAlly(this, target) && super.canAttack(target);
    }
}
