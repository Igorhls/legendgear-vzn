package dev.legendgear.item;

import dev.legendgear.LegendGear;
import dev.legendgear.entity.SpellBurst;
import dev.legendgear.registry.ModAttributes;
import dev.legendgear.registry.ModItems;
import dev.legendgear.registry.ModSounds;
import dev.legendgear.spell.SpellType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * Hold use to charge a spell and release it where you look. Letting go right as the charge completes makes a stronger
 * spell surge, and a critical melee hit casts a weaker one on the target.
 */
public class StaffItem extends Item {
    private static final int USE_DURATION = 72000;
    private static final int SURGE_WINDOW = 5;
    private static final double MAX_ARMOR = 25;

    /** Base numbers of a staff. {@code range}, {@code radius} and {@code power} are applied as attributes. */
    public record Stats(SpellType spell, double power, int melee, double radius, double range, float castSeconds,
            boolean hitsWater) {}

    private final Stats stats;

    public StaffItem(Stats stats, Properties properties) {
        super(properties.attributes(attributes(stats)));
        this.stats = stats;
    }

    private static ItemAttributeModifiers attributes(Stats stats) {
        ItemAttributeModifiers.Builder builder = ItemAttributeModifiers.builder()
                .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(BASE_ATTACK_DAMAGE_ID, stats.melee,
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                .add(Attributes.ATTACK_SPEED, new AttributeModifier(BASE_ATTACK_SPEED_ID, -2.4,
                        AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND);
        add(builder, ModAttributes.ARCANE_POWER, stats.power);
        add(builder, ModAttributes.SPELL_RADIUS, stats.radius);
        add(builder, ModAttributes.SPELL_RANGE, stats.range);
        return builder.build();
    }

    private static void add(ItemAttributeModifiers.Builder builder, Holder<Attribute> attribute, double value) {
        builder.add(attribute, new AttributeModifier(LegendGear.id("staff"), value,
                AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.HAND);
    }

    /** Ticks needed for a full charge: armor gets in the way of casting. */
    public int castTicks(LivingEntity caster) {
        double penalty = Mth.clamp(
                caster.getArmorValue() / MAX_ARMOR * caster.getAttributeValue(ModAttributes.ARMOR_PENALTY), 0, 0.95);
        return (int) (stats.castSeconds * 20 / (1 - penalty));
    }

    /** Charge progress for the HUD, from 0 to 1. */
    public float progress(LivingEntity caster, float partialTick) {
        return Mth.clamp((caster.getTicksUsingItem() + partialTick) / castTicks(caster), 0, 1);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public void onUseTick(Level level, LivingEntity entity, ItemStack stack, int remaining) {
        if (level.isClientSide) {
            return;
        }
        int elapsed = USE_DURATION - remaining;
        int total = castTicks(entity);
        for (int third = 1; third <= 3; third++) {
            if (elapsed == total * third / 3) {
                level.playSound(null, entity.blockPosition(), ModSounds.SPELL_CHARGE.get(), SoundSource.PLAYERS, 0.3F,
                        0.25F + third * 0.25F);
            }
        }
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity entity, int remaining) {
        int extra = USE_DURATION - remaining - castTicks(entity);
        if (extra < 0 || !(level instanceof ServerLevel serverLevel)) {
            return;
        }
        boolean surge = extra <= SURGE_WINDOW;
        double power = entity.getAttributeValue(ModAttributes.ARCANE_POWER);
        if (surge) {
            power += entity.getAttributeValue(ModAttributes.SPELL_SURGE);
            level.playSound(null, entity.blockPosition(), ModSounds.SPELL_CRIT.get(), SoundSource.PLAYERS, 0.3F, 1);
        }
        Vec3 from = entity.getEyePosition();
        Vec3 to = from.add(entity.getLookAngle().scale(entity.getAttributeValue(ModAttributes.SPELL_RANGE)));
        Vec3 target = level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER,
                stats.hitsWater ? ClipContext.Fluid.ANY : ClipContext.Fluid.NONE, entity)).getLocation();
        cast(serverLevel, entity, target, entity.getAttributeValue(ModAttributes.SPELL_RADIUS), power, surge);
        stack.hurtAndBreak(1, entity, LivingEntity.getSlotForHand(entity.getUsedItemHand()));
        if (entity instanceof Player player) {
            player.causeFoodExhaustion(1);
        }
    }

    private void cast(ServerLevel level, LivingEntity caster, Vec3 pos, double radius, double power, boolean surge) {
        // Water conducts: zaps spread much further in it.
        if (stats.spell == SpellType.ZAP && (level.getFluidState(BlockPos.containing(pos)).is(FluidTags.WATER)
                || level.getFluidState(BlockPos.containing(pos.subtract(0, 0.1, 0))).is(FluidTags.WATER))) {
            radius += 2.5;
            power += 2;
        }
        SpellBurst.cast(level, stats.spell, caster, pos, radius, power, surge);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        boolean critical = attacker.fallDistance > 0 && !attacker.onGround() && !attacker.onClimbable()
                && !attacker.isInWater() && !attacker.isPassenger();
        if (critical && attacker.level() instanceof ServerLevel level) {
            target.invulnerableTime = 0;
            cast(level, attacker, target.getBoundingBox().getCenter(),
                    attacker.getAttributeValue(ModAttributes.SPELL_RADIUS) / 2,
                    attacker.getAttributeValue(ModAttributes.ARCANE_POWER) / 2, false);
            stack.hurtAndBreak(1, attacker, EquipmentSlot.MAINHAND);
        }
        return true;
    }

    @Override
    public void postHurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(2, attacker, EquipmentSlot.MAINHAND);
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity entity) {
        return USE_DURATION;
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BOW;
    }

    @Override
    public int getEnchantmentValue() {
        return 15;
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack ingredient) {
        return ingredient.is(ModItems.AZURITE_DUST);
    }
}
