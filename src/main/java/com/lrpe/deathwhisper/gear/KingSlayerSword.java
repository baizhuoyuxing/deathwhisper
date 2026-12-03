package com.lrpe.deathwhisper.gear;

import com.lrpe.deathwhisper.Deathwhisper;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 诛王剑：斩杀亡灵法师后得到的战利品，属性略高于四凝之剑。
 *
 * <p>它的剑铭不是给玩家看的威胁，而是一条伏笔：<br>
 * 「未来你将会觐见它的真正主人」——这把剑现在只是借你之手。
 */
public class KingSlayerSword extends SwordItem {

    /** 诛王剑材质：耐久与附魔性都高于四凝之剑，代表它并非凡铁。 */
    public static final Tier TIER = new Tier() {
        @Override
        public int getUses() {
            return 2600;
        }

        @Override
        public float getSpeed() {
            return 9.5F;
        }

        /** 材质加成高于四凝之剑，让它是名副其实的「王」级武器。 */
        @Override
        public float getAttackDamageBonus() {
            return 4.5F;
        }

        @Override
        public TagKey<Block> getIncorrectBlocksForDrops() {
            return BlockTags.INCORRECT_FOR_NETHERITE_TOOL;
        }

        @Override
        public int getEnchantmentValue() {
            return 22;
        }

        @Override
        public Ingredient getRepairIngredient() {
            return Ingredient.of(Items.NETHERITE_INGOT);
        }
    };

    /** 剑的额外伤害参数：5(参数) + 4.5(材质bonus) + 1(玩家基础) = 显示攻击伤害 10。 */
    public static final int ATTACK_DAMAGE = 5;

    /** 攻速修饰符：基础 4.0 + (-2.4) = 实际攻速 1.6（与四凝之剑同速，胜在伤害）。 */
    public static final float ATTACK_SPEED_MODIFIER = -2.4F;

    public static final ResourceLocation ATTACK_DAMAGE_ID =
            ResourceLocation.fromNamespaceAndPath(Deathwhisper.MODID, "king_slayer_attack_damage");

    /** 主动·血焰斩：冷却 4 秒，扇形范围伤害 + 强击退。 */
    public static final int SLASH_COOLDOWN_TICKS = 80;
    public static final double SLASH_RANGE = 6.0;
    public static final float SLASH_DAMAGE = 9.0F;

    public KingSlayerSword(Properties properties) {
        super(TIER, properties.attributes(buildAttributes()));
    }

    /**
     * 右键血焰斩：扫出一道扇形血焰，对前方约 6 格、60° 内的所有活体造成伤害并击退。
     * 伤害来源是玩家普攻，因此能正常触发命中吸血、击杀成长与对亡灵法师的封印判定。
     */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player.getCooldowns().isOnCooldown(this)) {
            return InteractionResultHolder.pass(stack);
        }

        if (!level.isClientSide) {
            Vec3 eye = player.getEyePosition();
            Vec3 look = player.getLookAngle();
            AABB searchBox = player.getBoundingBox().inflate(SLASH_RANGE);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, searchBox,
                    e -> e != player && e.isAlive() && !e.isSpectator())) {
                Vec3 to = target.getEyePosition().subtract(eye);
                double distance = to.length();
                if (distance > SLASH_RANGE) {
                    continue;
                }
                // 贴身（1.5 格内）不看朝向，避免贴脸空斩；远处要求落在约 60° 扇形内
                if (distance > 1.5 && to.normalize().dot(look) < 0.5) {
                    continue;
                }
                target.hurt(player.damageSources().playerAttack(player), SLASH_DAMAGE);
                target.knockback(0.9, player.getX() - target.getX(), player.getZ() - target.getZ());
            }

            if (level instanceof ServerLevel server) {
                // 沿视线铺开的血焰弧
                for (int i = 0; i < 18; i++) {
                    double t = i / 17.0;
                    double dist = 1.2 + t * 4.2;
                    double spread = (t - 0.5) * 2.2;
                    Vec3 base = eye.add(look.scale(dist));
                    Vec3 right = Vec3.directionFromRotation(0.0F, player.getYRot() + 90.0F)
                            .scale(spread);
                    server.sendParticles(ParticleTypes.CRIMSON_SPORE,
                            base.x + right.x, base.y - 0.3 + right.y, base.z + right.z,
                            1, 0.02, 0.02, 0.02, 0.0);
                }
                server.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.2F, 0.6F);
                server.playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.BLAZE_SHOOT, SoundSource.PLAYERS, 0.7F, 0.7F);
            }

            player.getCooldowns().addCooldown(this, SLASH_COOLDOWN_TICKS);
        }

        player.swing(hand);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
    }

    private static ItemAttributeModifiers buildAttributes() {
        return ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE,
                        new AttributeModifier(ATTACK_DAMAGE_ID,
                                (double) ATTACK_DAMAGE + TIER.getAttackDamageBonus(),
                                AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED,
                        new AttributeModifier(BASE_ATTACK_SPEED_ID, (double) ATTACK_SPEED_MODIFIER,
                                AttributeModifier.Operation.ADD_VALUE),
                        EquipmentSlotGroup.MAINHAND)
                .build();
    }

    /** 技能说明 + 剑铭。 */
    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.deathwhisper.king_slayer_sword.ability_active")
                .withStyle(ChatFormatting.RED));
        tooltip.add(Component.translatable("item.deathwhisper.king_slayer_sword.ability_undead")
                .withStyle(ChatFormatting.DARK_GREEN));
        tooltip.add(Component.translatable("item.deathwhisper.king_slayer_sword.ability_lifesteal")
                .withStyle(ChatFormatting.DARK_RED));
        tooltip.add(Component.translatable("item.deathwhisper.king_slayer_sword.ability_growth")
                .withStyle(ChatFormatting.GOLD));
        tooltip.add(Component.translatable("item.deathwhisper.king_slayer_sword.ability_seal")
                .withStyle(ChatFormatting.DARK_PURPLE));
        tooltip.add(Component.empty());
        addLore(tooltip, "item.deathwhisper.king_slayer_sword.lore");
        addLore(tooltip, "item.deathwhisper.king_slayer_sword.lore2");
    }

    /** 剑铭：可多行，留空的键不占位。 */
    private static void addLore(List<Component> tooltip, String key) {
        Component line = Component.translatable(key).withStyle(ChatFormatting.LIGHT_PURPLE, ChatFormatting.ITALIC);
        if (!line.getString().isBlank()) {
            tooltip.add(line);
        }
    }
}
