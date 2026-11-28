package com.lrpe.deathwhisper.invasion;

import com.lrpe.deathwhisper.undead.BlackguardTitan;
import com.lrpe.deathwhisper.undead.Necromancer;
import com.lrpe.deathwhisper.undead.SkeletalPterosaur;
import com.lrpe.deathwhisper.undead.WraithArcher;
import net.minecraft.world.entity.Entity;

/**
 * 灵魂入侵军团（亡语阵营）的同阵营判定。
 *
 * <p>亡灵傀儡、游魂射手、黑铠殓骸同属入侵军团，彼此视为盟友：
 * 不互相选为目标、不互相反击。三者在目标筛选与 {@code canAttack}
 * 两处都调用本判定，避免「不主攻但被打后还手」的漏洞。
 */
public final class LegionAlliance {

    private LegionAlliance() {
    }

    /** 该实体是否属于入侵军团（与自身同阵营）。 */
    public static boolean isLegionMember(Entity entity) {
        return entity instanceof UndeadPuppet
                || entity instanceof WraithArcher
                || entity instanceof BlackguardTitan
                || entity instanceof Necromancer
                || entity instanceof SkeletalPterosaur;
    }

    /** 该实体是否是自身以外的军团盟友。 */
    public static boolean isLegionAlly(Entity self, Entity target) {
        return target != self && isLegionMember(target);
    }
}
