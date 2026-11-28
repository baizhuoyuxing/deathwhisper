package com.lrpe.deathwhisper.undead;

import com.lrpe.deathwhisper.proto.ProtoEntities;
import com.lrpe.deathwhisper.proto.ProtoSounds;
import com.lrpe.deathwhisper.realm.RealmDimensions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * 亡灵法师的技能实现（服务端结算，客户端只看粒子和施法动画）。
 *
 * <p>技能与阶段：
 * <ul>
 *   <li>{@link #shadowBolt} 暗影弹：远程单体魔法伤害，带灵魂火轨迹</li>
 *   <li>{@link #summon} 召唤亡灵：在身周环形生成 2 只黑铠殓骸</li>
 *   <li>{@link #shockwave} 灵魂漩涡：近身范围伤害 + 击退 + 缓慢</li>
 *   <li>{@link #deathGazeCharge} / {@link #deathGazeResolve} 死亡凝视：蓄力 2 秒后射线结算，扣血 + 缓慢 + 致盲</li>
 *   <li>{@link #phaseBlink} 相位闪现：目标跑远时贴脸，防风筝</li>
 * </ul>
 * 冷却与阶段推进在 {@link Necromancer#tick()} 里控制。
 */
public final class NecromancerSpells {

    /**
     * 王座厅内部可用边界（世界坐标，结构原点 x=-30、z=0，外墙在结构 x0~1/59~60、z63~64）。
     * 闪现落点必须收在墙内，避免法师相位到厅外/前广场甚至卡出地图。
     */
    private static final double HALL_MIN_X = -28.0;
    private static final double HALL_MAX_X = 28.0;
    private static final double HALL_MIN_Z = 2.0;
    private static final double HALL_MAX_Z = 62.0;

    /** 只有法师当前位于王座厅周边时才启用边界；主世界/其他场地的测试召唤不受限。 */
    private static final double HALL_NEAR_MIN_X = -36.0;
    private static final double HALL_NEAR_MAX_X = 36.0;
    private static final double HALL_NEAR_MIN_Z = -14.0;
    private static final double HALL_NEAR_MAX_Z = 72.0;

    private NecromancerSpells() {
    }

    /**
     * 闪现落点是否合法：在亡灵领域王座厅附近时，落点必须位于厅墙之内；
     * 其他维度/远离大厅的位置不额外限制。
     */
    private static boolean blinkInsideArena(ServerLevel level, Necromancer boss, double x, double z) {
        if (!level.dimension().equals(RealmDimensions.UNDEAD_REALM)) {
            return true;
        }
        boolean nearHall = boss.getX() > HALL_NEAR_MIN_X && boss.getX() < HALL_NEAR_MAX_X
                && boss.getZ() > HALL_NEAR_MIN_Z && boss.getZ() < HALL_NEAR_MAX_Z;
        if (!nearHall) {
            return true;
        }
        return x >= HALL_MIN_X && x <= HALL_MAX_X
                && z >= HALL_MIN_Z && z <= HALL_MAX_Z;
    }

    /** 暗影弹：从胸口射向目标，命中扣血并留下灵魂粒子。 */
    public static void shadowBolt(Necromancer boss, LivingEntity target) {
        if (!(boss.level() instanceof ServerLevel level)) {
            return;
        }

        Vec3 from = boss.position().add(0.0, 3.0, 0.0);
        Vec3 to = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0);

        for (int i = 0; i <= 14; i++) {
            Vec3 p = from.lerp(to, i / 14.0);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                    p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.01);
        }
        level.sendParticles(ParticleTypes.SOUL, to.x, to.y, to.z, 14, 0.35, 0.35, 0.35, 0.03);

        target.hurt(boss.damageSources().indirectMagic(boss, boss), 3.0F);

        level.playSound(null, boss.getX(), boss.getY(), boss.getZ(),
                ProtoSounds.NECRO_BOLT.get(), SoundSource.HOSTILE, 0.9F, 1.0F);
    }

    /** 灵魂漩涡：半径 7 格内的玩家受伤、被推开并陷入缓慢。 */
    public static void shockwave(Necromancer boss) {
        if (!(boss.level() instanceof ServerLevel level)) {
            return;
        }

        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                boss.getX(), boss.getY() + 0.6, boss.getZ(), 90, 3.2, 0.25, 3.2, 0.04);
        level.sendParticles(ParticleTypes.SOUL,
                boss.getX(), boss.getY() + 1.2, boss.getZ(), 60, 2.6, 0.5, 2.6, 0.06);

        List<LivingEntity> victims = level.getEntitiesOfClass(LivingEntity.class,
                boss.getBoundingBox().inflate(7.0),
                e -> e != boss && !Necromancer.isUndeadFaction(e));
        for (LivingEntity victim : victims) {
            Vec3 dir = victim.position().subtract(boss.position()).normalize();
            victim.hurt(boss.damageSources().indirectMagic(boss, boss), 3.0F);
            victim.push(dir.x * 1.1, 0.45, dir.z * 1.1);
            victim.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200, 1));
        }

        level.playSound(null, boss.getX(), boss.getY(), boss.getZ(),
                ProtoSounds.NECRO_VORTEX.get(), SoundSource.HOSTILE, 1.05F, 0.95F);
    }

    /** 召唤亡灵军团：在身周环形生成 2 只黑铠殓骸。 */
    public static void summon(Necromancer boss) {
        if (!(boss.level() instanceof ServerLevel level)) {
            return;
        }

        // 固定阵容：2 只黑铠殓骸，沿 Boss 两侧均匀散开
        int total = 2;
        spawnRing(level, boss, ProtoEntities.BLACKGUARD_TITAN.get(), 2, 0, total);

        level.sendParticles(ParticleTypes.SOUL,
                boss.getX(), boss.getY() + 1.0, boss.getZ(), 48, 2.2, 0.8, 2.2, 0.08);
        level.playSound(null, boss.getX(), boss.getY(), boss.getZ(),
                ProtoSounds.NECRO_SUMMON.get(), SoundSource.HOSTILE, 1.0F, 0.9F);
    }

    /**
     * 在 Boss 周围环形位置生成 {@code count} 只指定生物。
     *
     * <p>返回下一个可用环位序号，便于多种生物共用一圈而不重叠。
     */
    private static int spawnRing(ServerLevel level, Necromancer boss,
                                 EntityType<? extends Mob> type, int count,
                                 int startIndex, int total) {
        for (int i = 0; i < count; i++) {
            Mob mob = type.create(level);
            if (mob == null) {
                continue;
            }
            int slot = startIndex + i;
            double angle = (Math.PI * 2.0 / total) * slot
                    + boss.getRandom().nextDouble() * 0.35;
            double radius = 3.5 + boss.getRandom().nextDouble() * 2.0;
            mob.moveTo(boss.getX() + Math.cos(angle) * radius,
                    boss.getY() + 0.1,
                    boss.getZ() + Math.sin(angle) * radius,
                    boss.getYRot(), 0.0F);
            mob.setPersistenceRequired();
            // 打上主人标记，Boss 阵亡时据此让军团一起消散
            mob.addTag(Necromancer.MINION_TAG);
            level.addFreshEntity(mob);
        }
        return startIndex + count;
    }

    /**
     * 死亡凝视·蓄力阶段：把朝向锁向目标并在眼位聚拢魂火。
     *
     * <p>这是给玩家的<b>反应窗口</b>（40 tick ≈ 2 秒）：看到眼位亮起就往后退或找掩体。
     */
    public static void deathGazeCharge(Necromancer boss, LivingEntity target) {
        if (!(boss.level() instanceof ServerLevel level)) {
            return;
        }

        faceToward(boss, target);
        Vec3 eye = boss.position().add(0.0, 3.2, 0.0);

        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                eye.x, eye.y, eye.z, 24, 0.55, 0.55, 0.55, 0.02);
        level.sendParticles(ParticleTypes.SOUL,
                eye.x, eye.y, eye.z, 16, 0.75, 0.75, 0.75, 0.01);
        level.playSound(null, boss.getX(), boss.getY(), boss.getZ(),
                ProtoSounds.NECRO_GAZE.get(), SoundSource.HOSTILE, 0.95F, 0.9F);
    }

    /**
     * 死亡凝视·结算：蓄力结束，再锁定一次并画射线。
     *
     * <p>只有目标仍在 15 格内才命中——玩家在这 2 秒里退到 15 格外即可完全躲掉。
     * 命中后扣 4 点魔法伤害，附加 9 秒缓慢与 2.5 秒致盲。
     */
    public static void deathGazeResolve(Necromancer boss, LivingEntity target) {
        if (!(boss.level() instanceof ServerLevel level)) {
            return;
        }

        faceToward(boss, target);

        Vec3 eye = boss.position().add(0.0, 3.2, 0.0);
        Vec3 mid = target.position().add(0.0, target.getBbHeight() * 0.5, 0.0);
        double dist = eye.distanceTo(mid);

        int steps = 24;
        for (int i = 0; i <= steps; i++) {
            Vec3 p = eye.lerp(mid, i / (double) steps);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                    p.x, p.y, p.z, 1, 0.0, 0.0, 0.0, 0.0);
        }

        if (dist <= 15.0) {
            target.hurt(boss.damageSources().indirectMagic(boss, boss), 4.0F);
            if (target instanceof Player p) {
                p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 180, 1));
                p.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 50, 0));
            }
            level.sendParticles(ParticleTypes.SQUID_INK,
                    mid.x, mid.y, mid.z, 12, 0.4, 0.4, 0.4, 0.02);
            level.playSound(null, boss.getX(), boss.getY(), boss.getZ(),
                    ProtoSounds.NECRO_BOLT.get(), SoundSource.HOSTILE, 0.8F, 1.35F);
        } else {
            // 落空：只在目标处散一小簇魂火，提示"刚才差点被打中"
            level.sendParticles(ParticleTypes.SOUL,
                    mid.x, mid.y, mid.z, 8, 0.4, 0.4, 0.4, 0.03);
        }
    }

    /** 立刻让 Boss 面向目标：直接改 yaw，不等 LookControl 下一 tick 生效。 */
    private static void faceToward(Necromancer boss, LivingEntity target) {
        double dx = target.getX() - boss.getX();
        double dz = target.getZ() - boss.getZ();
        float yaw = (float) (Mth.atan2(dz, dx) * (180.0 / Math.PI)) - 90.0F;
        boss.setYRot(yaw);
        boss.setYHeadRot(yaw);
        boss.setYBodyRot(yaw);
    }

    /**
     * 相位闪现：受击时撕开虚空，在目标周身重新出现。
     *
     * <p>落点优先取远距（目标水平半径 8–12 格随机角度），整圈被方块封死时退到
     * 3–5 格的近距再试；两轮都找不到空位就放弃本次闪现，避免卡进方块。
     * Y 沿用目标脚下高度，避免穿地或悬空太远。
     */
    public static void phaseBlink(Necromancer boss, LivingEntity target) {
        if (!(boss.level() instanceof ServerLevel level)) {
            return;
        }

        Vec3 origin = boss.position();
        level.sendParticles(ParticleTypes.SOUL,
                origin.x, origin.y + 1.2, origin.z, 36, 1.0, 1.6, 1.0, 0.05);

        AABB box = boss.getBoundingBox();
        double x = origin.x;
        double y = origin.y;
        double z = origin.z;
        boolean placed = false;
        for (int ring = 0; ring < 2 && !placed; ring++) {
            double minRadius = ring == 0 ? 8.0 : 3.0;
            double span = ring == 0 ? 4.0 : 2.0;
            for (int attempt = 0; attempt < 8 && !placed; attempt++) {
                double angle = boss.getRandom().nextDouble() * Math.PI * 2.0;
                double radius = minRadius + boss.getRandom().nextDouble() * span;
                double cx = target.getX() + Math.cos(angle) * radius;
                double cy = target.getY();
                double cz = target.getZ() + Math.sin(angle) * radius;
                if (!blinkInsideArena(level, boss, cx, cz)) {
                    continue;
                }
                if (level.noCollision(boss, box.move(cx - origin.x, cy - origin.y, cz - origin.z))) {
                    x = cx;
                    y = cy;
                    z = cz;
                    placed = true;
                }
            }
        }
        if (!placed) {
            return;
        }

        boss.teleportTo(x, y, z);
        boss.getNavigation().stop();
        boss.getLookControl().setLookAt(target, 30.0F, 30.0F);

        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                x, y + 1.2, z, 36, 1.0, 1.6, 1.0, 0.05);
        level.playSound(null, x, y, z,
                ProtoSounds.NECRO_BLINK.get(), SoundSource.HOSTILE, 0.85F, 0.85F);
    }
}
