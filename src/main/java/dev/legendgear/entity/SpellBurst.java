package dev.legendgear.entity;

import dev.legendgear.block.Harvestable;
import dev.legendgear.registry.ModDamageTypes;
import dev.legendgear.registry.ModEffects;
import dev.legendgear.registry.ModEntities;
import dev.legendgear.registry.ModSounds;
import dev.legendgear.spell.SpellType;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A sphere of magic that hits everything inside it once, and may alter blocks. */
public class SpellBurst extends Projectile {
    private static final EntityDataAccessor<Integer> SPELL =
            SynchedEntityData.defineId(SpellBurst.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(SpellBurst.class, EntityDataSerializers.FLOAT);
    private static final float BLOCK_MARGIN = 0.25F;
    private static final float SELF_BLAST_DAMAGE = 4;

    private float power;
    private boolean critical;
    private final Set<Entity> alreadyHit = new HashSet<>();

    public SpellBurst(EntityType<? extends SpellBurst> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    public static void cast(ServerLevel level, SpellType spell, @Nullable Entity caster, Vec3 pos, double radius,
            double power, boolean critical) {
        SpellBurst burst = new SpellBurst(ModEntities.SPELL_BURST.get(), level);
        burst.setOwner(caster);
        burst.setPos(pos);
        burst.entityData.set(SPELL, spell.ordinal());
        burst.entityData.set(RADIUS, (float) radius);
        burst.power = (float) power;
        burst.critical = critical;
        level.addFreshEntity(burst);
    }

    public SpellType spell() {
        return SpellType.values()[Mth.clamp(entityData.get(SPELL), 0, SpellType.values().length - 1)];
    }

    public float radius() {
        return entityData.get(RADIUS);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(SPELL, 0);
        builder.define(RADIUS, 1F);
    }

    @Override
    public void tick() {
        super.tick();
        if (!(level() instanceof ServerLevel level)) {
            particles();
            return;
        }
        if (tickCount == 1) {
            level.playSound(null, blockPosition(), sound(), SoundSource.PLAYERS, 2, 1);
            changeBlocks(level);
        }
        float radius = radius();
        Vec3 center = position();
        for (Entity target : level.getEntities(this, AABB.ofSize(center, 0, 0, 0).inflate(radius))) {
            if (target.isAlive() && !target.isSpectator() && isWithin(target.getBoundingBox(), center, radius)
                    && alreadyHit.add(target)) {
                hit(level, target);
            }
        }
        if (tickCount >= spell().duration) {
            discard();
        }
    }

    private static boolean isWithin(AABB box, Vec3 center, float radius) {
        return box.distanceToSqr(center) <= radius * radius;
    }

    private void hit(ServerLevel level, Entity target) {
        Entity caster = getOwner();
        SpellType spell = spell();
        if (spell == SpellType.BLAST) {
            if (target instanceof LivingEntity) {
                hurt(level, target, ModDamageTypes.BLAST_SHELL, target == caster ? SELF_BLAST_DAMAGE : power);
            }
            push(target, target.position().subtract(position()).normalize().scale(0.5));
            return;
        }
        // The original also hit the caster, which made aiming at your feet deadly.
        if (!(target instanceof LivingEntity living) || target == caster) {
            return;
        }
        switch (spell) {
            case TWINKLE -> {
                hurt(level, living, ModDamageTypes.TWINKLE_SPELL, power * 2);
                if (critical) {
                    living.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 30));
                }
            }
            case FIRE -> {
                if (!living.fireImmune()) {
                    hurt(level, living, ModDamageTypes.FIRE_SPELL, power * 2);
                    living.igniteForSeconds(power * 2);
                }
            }
            case ZAP -> hurt(level, living, ModDamageTypes.ZAP_SPELL, power * (living.isInWaterOrRain() ? 3 : 2));
            case ICE -> {
                if (living.fireImmune()) {
                    hurt(level, living, ModDamageTypes.ICE_SPELL, power * 3);
                } else if (!(living instanceof SnowGolem)) {
                    hurt(level, living, ModDamageTypes.ICE_SPELL, power * 1.5F);
                    living.addEffect(new MobEffectInstance(ModEffects.HOBBLED, (int) (power * 20), 5));
                }
                living.clearFire();
                return;
            }
            default -> {}
        }
        Vec3 away = living.position().subtract((caster == null ? this : caster).position()).normalize();
        push(living, new Vec3(away.x * 0.15, 0.15, away.z * 0.15));
    }

    private void hurt(ServerLevel level, Entity target, ResourceKey<DamageType> type, float amount) {
        target.hurt(ModDamageTypes.source(level, type, this, getOwner()), amount);
    }

    private static void push(Entity target, Vec3 motion) {
        target.push(motion.x, motion.y, motion.z);
        target.hurtMarked = true;
    }

    private void changeBlocks(ServerLevel level) {
        SpellType spell = spell();
        if (spell != SpellType.BLAST && spell != SpellType.FIRE && spell != SpellType.ICE) {
            return;
        }
        double reach = radius() + BLOCK_MARGIN;
        Vec3 center = position();
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(center.subtract(reach, reach, reach)),
                BlockPos.containing(center.add(reach, reach, reach)))) {
            if (Vec3.atCenterOf(pos).distanceToSqr(center) > reach * reach
                    || !Bomb.mayBreak(level, getOwner(), pos)) {
                continue;
            }
            BlockState state = level.getBlockState(pos);
            if (spell == SpellType.ICE) {
                if (state.is(Blocks.WATER) && state.getFluidState().isSource()) {
                    level.setBlockAndUpdate(pos, Blocks.ICE.defaultBlockState());
                }
            } else if (spell == SpellType.FIRE) {
                if (state.is(Blocks.ICE) || state.is(Blocks.FROSTED_ICE)) {
                    level.setBlockAndUpdate(pos, Blocks.WATER.defaultBlockState());
                }
            } else if (state.getBlock() instanceof Harvestable plant) {
                plant.harvest(level, pos.immutable(), state, getOwner());
            } else if (state.is(Blocks.COBBLESTONE) || !state.isAir() && state.getFluidState().isEmpty()
                    && !state.hasBlockEntity() && state.getDestroySpeed(level, pos) == 0) {
                level.destroyBlock(pos, true, getOwner());
            }
        }
    }

    private SoundEvent sound() {
        return switch (spell()) {
            case TWINKLE -> ModSounds.SPELL_TWINKLE.get();
            case BLAST -> SoundEvents.GENERIC_EXPLODE.value();
            case FIRE -> SoundEvents.FIRECHARGE_USE;
            case ZAP -> SoundEvents.TRIDENT_THUNDER.value();
            case ICE -> SoundEvents.PLAYER_HURT_FREEZE;
        };
    }

    private void particles() {
        ParticleOptions particle = switch (spell()) {
            case TWINKLE -> ParticleTypes.END_ROD;
            case BLAST -> ParticleTypes.EXPLOSION;
            case FIRE -> ParticleTypes.FLAME;
            case ZAP -> ParticleTypes.ELECTRIC_SPARK;
            case ICE -> ParticleTypes.SNOWFLAKE;
        };
        int count = spell() == SpellType.BLAST ? 2 : 8;
        for (int i = 0; i < count; i++) {
            Vec3 offset = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize()
                    .scale(radius() * Math.cbrt(random.nextDouble()));
            level().addParticle(particle, getX() + offset.x, getY() + offset.y, getZ() + offset.z,
                    0, spell() == SpellType.FIRE ? 0.06 : 0, 0);
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
