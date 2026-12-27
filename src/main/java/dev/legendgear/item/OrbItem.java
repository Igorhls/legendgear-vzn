package dev.legendgear.item;

import dev.legendgear.entity.SpellBurst;
import dev.legendgear.entity.ThrownOrb;
import dev.legendgear.spell.SpellType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.EffectCures;

/** A starglass orb that shatters where it lands. */
public class OrbItem extends Item implements ProjectileItem {
    private static final float THROW_SPEED = 1;

    /** What happens when an orb shatters; {@code pos} is the free block next to the impact. */
    @FunctionalInterface
    public interface Content {
        void release(ServerLevel level, Entity thrower, Vec3 impact, BlockPos pos);
    }

    private final Content content;

    public OrbItem(Content content, Properties properties) {
        super(properties);
        this.content = content;
    }

    public static Content spell(SpellType spell, double radius, double power) {
        return (level, thrower, impact, pos) ->
                SpellBurst.cast(level, spell, thrower, impact, radius, power, false);
    }

    /** Splashes shallow flowing liquid, which drains away by itself. */
    public static Content flood(boolean lava, double radius) {
        return (level, thrower, impact, pos) -> {
            if (!lava && level.dimensionType().ultraWarm()) {
                level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.5F, 2);
                return;
            }
            BlockState liquid = (lava ? Blocks.LAVA : Blocks.WATER).defaultBlockState()
                    .setValue(LiquidBlock.LEVEL, lava ? 2 : 1);
            int reach = (int) Math.ceil(radius);
            for (BlockPos near : BlockPos.betweenClosed(pos.offset(-reach, -reach, -reach),
                    pos.offset(reach, reach, reach))) {
                if (near.distSqr(pos) <= radius * radius && level.isEmptyBlock(near)
                        && (!(thrower instanceof Player player) || player.mayInteract(level, near))) {
                    level.setBlockAndUpdate(near, liquid);
                }
            }
        };
    }

    /** The original never gave the milk shell an effect; here it cures everyone it splashes. */
    public static Content cure(double radius) {
        return (level, thrower, impact, pos) -> {
            level.sendParticles(net.minecraft.core.particles.ParticleTypes.CLOUD, impact.x, impact.y, impact.z, 40,
                    radius / 3, radius / 3, radius / 3, 0.02);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                    AABB.ofSize(impact, 0, 0, 0).inflate(radius))) {
                target.removeEffectsCuredBy(EffectCures.MILK);
            }
        };
    }

    public void shatter(ServerLevel level, Entity thrower, Vec3 impact, BlockPos pos) {
        content.release(level, thrower, impact, pos);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!level.isClientSide) {
            ThrownOrb orb = new ThrownOrb(level, player, stack);
            orb.shootFromRotation(player, player.getXRot(), player.getYRot(), 0, THROW_SPEED, 1);
            level.addFreshEntity(orb);
            level.playSound(null, player.blockPosition(), SoundEvents.SNOWBALL_THROW, SoundSource.PLAYERS, 0.5F, 0.6F);
        }
        stack.consume(1, player);
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }

    @Override
    public Projectile asProjectile(Level level, Position pos, ItemStack stack, Direction direction) {
        return new ThrownOrb(level, pos.x(), pos.y(), pos.z(), stack);
    }
}
