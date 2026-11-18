package com.lrpe.magiccloak.undead;

import com.lrpe.magiccloak.invasion.LegionAlliance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.RangedAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.RangedAttackMob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/**
 * 普通怪「游魂射手」：骷髅式人形亡灵，远程投掷 {@link SoulShard}。
 *
 * <p>通过 {@link RangedAttackGoal} 保持距离、在视野内周期投掷灵魂碎片；玩家靠近时
 * 目标会驱动其走位重新拉开距离。本阶段只做实体与刷怪蛋，不接入自然生成。
 */
public class WraithArcher extends Monster implements RangedAttackMob {

    public WraithArcher(EntityType<? extends WraithArcher> type, Level level) {
        super(type, level);
    }

    /** 游魂射手属性：中等血量、标准移速、较大索敌范围；近战伤害较低，主要靠投射物。 */
    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 16.0)
                .add(Attributes.MOVEMENT_SPEED, 0.32)
                .add(Attributes.ATTACK_DAMAGE, 2.0)
                .add(Attributes.FOLLOW_RANGE, 24.0);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        // 远程：移动速度 1.0、攻击间隔 20 tick、射程 15 格
        this.goalSelector.addGoal(2, new RangedAttackGoal(this, 1.0, 20, 15.0F));
        this.goalSelector.addGoal(7, new WaterAvoidingRandomStrollGoal(this, 0.8));
        this.goalSelector.addGoal(8, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(9, new RandomLookAroundGoal(this));

        this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
        // 与亡灵傀儡一致：猎杀附近任意生物，但同军团（傀儡/黑铠/自身）一律排除
        this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(
                this, LivingEntity.class, 10, true, false,
                target -> !LegionAlliance.isLegionAlly(this, target)));
    }

    /** 不攻击同阵营盟友（亡灵傀儡、黑铠殓骸），被误伤也不还手。 */
    @Override
    public boolean canAttack(LivingEntity target) {
        return !LegionAlliance.isLegionAlly(this, target) && super.canAttack(target);
    }

    @Override
    public void performRangedAttack(LivingEntity target, float velocity) {
        SoulShard shard = new SoulShard(this.level(), this);
        double dx = target.getX() - this.getX();
        double dy = target.getY(0.3333333333333333) - shard.getY();
        double dz = target.getZ() - this.getZ();
        double horiz = Math.sqrt(dx * dx + dz * dz);
        // 速度 1.6、散射 6.0；按水平距离补偿抛物线高度
        shard.shoot(dx, dy + horiz * 0.2, dz, 1.6F, 6.0F);
        this.playSound(SoundEvents.SKELETON_SHOOT, 1.0F,
                1.0F / (this.getRandom().nextFloat() * 0.4F + 0.8F));
        this.level().addFreshEntity(shard);
    }
}
