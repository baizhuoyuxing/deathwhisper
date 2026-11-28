package com.lrpe.deathwhisper.gear;

import com.lrpe.deathwhisper.Deathwhisper;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * 掠空骨爪：翼龙掉落骨片制成的快速近战武器。
 *
 * <p>右键沿视线冲刺；在空中右键改为下压俯冲，落地造成范围伤害与击退。
 * 冲刺/俯冲共用冷却。俯冲状态由物品库存 tick 推进，不依赖客户端按键包。
 */
public class SkyRipperClaw extends SwordItem {

    public static final Tier TIER = new Tier() {
        @Override public int getUses() { return 420; }
        @Override public float getSpeed() { return 6.5F; }
        @Override public float getAttackDamageBonus() { return 3.0F; }
        @Override public net.minecraft.tags.TagKey<net.minecraft.world.level.block.Block> getIncorrectBlocksForDrops() {
            return net.minecraft.tags.BlockTags.INCORRECT_FOR_IRON_TOOL;
        }
        @Override public int getEnchantmentValue() { return 16; }
        @Override public Ingredient getRepairIngredient() { return Ingredient.of(net.minecraft.world.item.Items.BONE); }
    };

    /** 3 基础 + 3 材质 + 1 玩家 = 7 点伤害。 */
    public static final int ATTACK_DAMAGE = 3;
    /** 攻速修饰 -1.6：实际 2.4 次/秒，比普通剑快。 */
    public static final float ATTACK_SPEED = -1.6F;
    public static final int COOLDOWN_TICKS = 100;
    public static final float DIVE_DAMAGE = 6.0F;

    private static final ResourceLocation DAMAGE_ID =
            ResourceLocation.fromNamespaceAndPath(Deathwhisper.MODID, "sky_ripper_damage");

    /** 正在俯冲的玩家；value 为剩余保护 tick，防止异常状态永久残留。 */
    private static final Map<UUID, Integer> DIVING = new HashMap<>();

    public SkyRipperClaw(Properties properties) {
        super(TIER, properties.attributes(buildAttributes()));
    }

    private static ItemAttributeModifiers buildAttributes() {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(DAMAGE_ID,
                                (double) ATTACK_DAMAGE + TIER.getAttackDamageBonus(),
                                AttributeModifier.Operation.ADD_VALUE),
                        net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(BASE_ATTACK_SPEED_ID, ATTACK_SPEED,
                                AttributeModifier.Operation.ADD_VALUE),
                        net.minecraft.world.entity.EquipmentSlotGroup.MAINHAND)
                .build();
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.fail(stack);
        }

        if (!level.isClientSide()) {
            Vec3 look = player.getLookAngle();
            if (!player.onGround()) {
                DIVING.put(player.getUUID(), 50);
                player.setDeltaMovement(look.x * 0.35D, -1.35D, look.z * 0.35D);
            } else {
                player.setDeltaMovement(look.x * 1.55D, 0.28D, look.z * 1.55D);
            }
            player.hurtMarked = true;
            player.getCooldowns().addCooldown(this, COOLDOWN_TICKS);
            level.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.PLAYER_ATTACK_SWEEP, player.getSoundSource(), 0.8F, 1.25F);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, net.minecraft.world.entity.Entity entity,
                              int slot, boolean selected) {
        if (level.isClientSide() || !(entity instanceof ServerPlayer player)) {
            return;
        }

        Integer remain = DIVING.get(player.getUUID());
        if (remain == null) {
            return;
        }

        player.fallDistance = 0.0F;
        if (player.onGround() || remain <= 0) {
            DIVING.remove(player.getUUID());
            if (player.onGround()) {
                diveImpact(player, level);
            }
            return;
        }
        DIVING.put(player.getUUID(), remain - 1);
    }

    private void diveImpact(ServerPlayer player, Level level) {
        AABB area = player.getBoundingBox().inflate(2.6D, 1.2D, 2.6D);
        List<LivingEntity> targets = level.getEntitiesOfClass(LivingEntity.class, area,
                target -> target != player && target.isAlive() && !player.isAlliedTo(target));

        DamageSource source = player.damageSources().playerAttack(player);
        for (LivingEntity target : targets) {
            if (target.hurt(source, DIVE_DAMAGE)) {
                target.knockback(0.85D, player.getX() - target.getX(), player.getZ() - target.getZ());
            }
        }

        if (level instanceof ServerLevel server) {
            server.sendParticles(ParticleTypes.SWEEP_ATTACK,
                    player.getX(), player.getY() + 0.4D, player.getZ(),
                    12, 1.4D, 0.3D, 1.4D, 0.02D);
            server.sendParticles(ParticleTypes.CLOUD,
                    player.getX(), player.getY() + 0.1D, player.getZ(),
                    18, 1.1D, 0.1D, 1.1D, 0.03D);
        }
        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_STRONG, player.getSoundSource(), 1.0F, 0.8F);
    }
}
