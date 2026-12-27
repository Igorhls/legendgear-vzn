package dev.legendgear.entity;

import dev.legendgear.registry.ModDamageTypes;
import dev.legendgear.registry.ModEntities;
import dev.legendgear.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The lasting magic released by medallions, amulets and augmented swords. */
public class ElementalEffect extends Projectile {
    public enum Kind { QUAKE, FIREBLAST, ARROW_STORM, WHIRLWIND }

    private static final EntityDataAccessor<Integer> KIND =
            SynchedEntityData.defineId(ElementalEffect.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Float> RADIUS =
            SynchedEntityData.defineId(ElementalEffect.class, EntityDataSerializers.FLOAT);

    private static final int QUAKE_TICKS = 60;
    private static final int QUAKE_PULSE = 7;
    private static final float QUAKE_GROWTH = 0.2F;
    private static final double QUAKE_HEIGHT = 2;
    private static final int FIREBLAST_FUSE = 60;
    private static final int FIREBLAST_TICKS = 70;
    private static final int ARROW_STORM_TICKS = 50;
    private static final double ARROW_DAMAGE = 5 / 2.0;
    private static final int WHIRLWIND_TICKS = 30;

    private float damage;
    private boolean sparesOwner;
    private Vec3 heading = Vec3.ZERO;

    public ElementalEffect(EntityType<? extends ElementalEffect> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    private ElementalEffect(Level level, Kind kind, @Nullable Entity owner, Vec3 pos, float radius, float damage,
            boolean sparesOwner) {
        this(ModEntities.ELEMENTAL_EFFECT.get(), level);
        setOwner(owner);
        setPos(pos);
        entityData.set(KIND, kind.ordinal());
        entityData.set(RADIUS, radius);
        this.damage = damage;
        this.sparesOwner = sparesOwner;
    }

    /** Shockwaves that hurt and launch everything standing on the ground, out to {@code radius}. */
    public static void quake(Level level, @Nullable Entity owner, Vec3 pos, float radius, float damage,
            boolean sparesOwner) {
        level.addFreshEntity(new ElementalEffect(level, Kind.QUAKE, owner, pos, radius, damage, sparesOwner));
    }

    public static void fireblast(Level level, @Nullable Entity owner, Vec3 pos) {
        level.addFreshEntity(new ElementalEffect(level, Kind.FIREBLAST, owner, pos, 8, 15, false));
    }

    /** Arrows raining from {@code pos} in a direction. */
    public static void arrowStorm(Level level, @Nullable Entity owner, Vec3 pos, Vec3 heading) {
        ElementalEffect storm = new ElementalEffect(level, Kind.ARROW_STORM, owner, pos, 1.5F, 0, true);
        storm.heading = heading.normalize();
        level.addFreshEntity(storm);
    }

    /** A gust that sweeps creatures and items along. */
    public static void whirlwind(Level level, Entity owner, Vec3 pos, Vec3 velocity) {
        ElementalEffect wind = new ElementalEffect(level, Kind.WHIRLWIND, owner, pos, 2, 0, true);
        wind.setDeltaMovement(velocity);
        level.addFreshEntity(wind);
    }

    public static float maxQuakeRadius() {
        return 1 + QUAKE_GROWTH * QUAKE_TICKS;
    }

    public Kind kind() {
        return Kind.values()[Mth.clamp(entityData.get(KIND), 0, Kind.values().length - 1)];
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(KIND, 0);
        builder.define(RADIUS, 0F);
    }

    @Override
    public void tick() {
        super.tick();
        float radius = entityData.get(RADIUS);
        ServerLevel server = level() instanceof ServerLevel serverLevel ? serverLevel : null;
        switch (kind()) {
            case QUAKE -> quakeTick(server, radius);
            case FIREBLAST -> fireblastTick(server, radius);
            case ARROW_STORM -> arrowStormTick(server, radius);
            case WHIRLWIND -> whirlwindTick(server, radius);
        }
    }

    private void quakeTick(@Nullable ServerLevel server, float maxRadius) {
        float radius = Math.min(maxRadius, 1 + tickCount * QUAKE_GROWTH);
        if (server == null) {
            for (int i = 0; i < 6; i++) {
                double angle = random.nextDouble() * Mth.TWO_PI;
                double x = getX() + Math.cos(angle) * radius;
                double z = getZ() + Math.sin(angle) * radius;
                BlockState ground = level().getBlockState(BlockPos.containing(x, getY() - 0.5, z));
                if (ground.getRenderShape() != RenderShape.INVISIBLE) {
                    level().addParticle(new BlockParticleOption(ParticleTypes.BLOCK, ground), x, getY() + 0.1, z,
                            0, 0.3, 0);
                }
            }
            return;
        }
        if (tickCount % QUAKE_PULSE == 1) {
            server.playSound(null, blockPosition(), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS, 0.6F,
                    0.5F);
            for (LivingEntity target : targets(server, radius)) {
                if (target.onGround() && Math.abs(target.getY() - getY()) <= QUAKE_HEIGHT && target.hurt(
                        ModDamageTypes.source(server, ModDamageTypes.QUAKE, this, getOwner()), damage)) {
                    target.push(random.nextGaussian() * 0.3, 0.5, random.nextGaussian() * 0.3);
                    target.hurtMarked = true;
                }
            }
        }
        if (radius >= maxRadius || tickCount >= QUAKE_TICKS) {
            discard();
        }
    }

    private void fireblastTick(@Nullable ServerLevel server, float maxRadius) {
        if (server == null) {
            if (tickCount < FIREBLAST_FUSE) {
                double progress = 1 - Math.pow(1 - (double) tickCount / FIREBLAST_FUSE, 3);
                for (int arm = 0; arm < 3; arm++) {
                    double angle = progress * Mth.TWO_PI * 2 + arm * Mth.TWO_PI / 3;
                    level().addParticle(ParticleTypes.FLAME, getX() + Math.cos(angle) * maxRadius * progress,
                            getY() + 0.1, getZ() + Math.sin(angle) * maxRadius * progress, 0, 0.05, 0);
                }
            } else {
                for (int i = 0; i < 30; i++) {
                    level().addParticle(i % 6 == 0 ? ParticleTypes.LAVA : ParticleTypes.FLAME,
                            getX() + random.nextGaussian() * maxRadius / 2, getY(),
                            getZ() + random.nextGaussian() * maxRadius / 2, 0, 0.3, 0);
                }
            }
            return;
        }
        if (tickCount == 1) {
            server.playSound(null, blockPosition(), ModSounds.FIRE_BUILD.get(), SoundSource.PLAYERS, 3, 1);
        } else if (tickCount == FIREBLAST_FUSE) {
            for (float pitch = 0.8F; pitch < 1.3F; pitch += 0.2F) {
                server.playSound(null, blockPosition(), SoundEvents.GHAST_SHOOT, SoundSource.PLAYERS, 3, pitch);
            }
            for (LivingEntity target : targets(server, maxRadius)) {
                target.hurt(ModDamageTypes.source(server, ModDamageTypes.FIREBLAST, this, getOwner()), damage);
                target.igniteForSeconds(10);
            }
        } else if (tickCount >= FIREBLAST_TICKS) {
            discard();
        }
    }

    private void arrowStormTick(@Nullable ServerLevel server, float radius) {
        if (server == null) {
            level().addParticle(ParticleTypes.CLOUD, getRandomX(radius), getY(), getRandomZ(radius), 0, 0, 0);
            return;
        }
        if (tickCount == 1) {
            server.playSound(null, blockPosition(), ModSounds.WHIRLWIND.get(), SoundSource.PLAYERS, 1, 1.2F);
        }
        Vec3 from = position().add(random.nextGaussian() * radius, random.nextGaussian() * radius / 2,
                random.nextGaussian() * radius);
        Arrow arrow = new Arrow(server, from.x, from.y, from.z, new ItemStack(Items.ARROW), null);
        arrow.setOwner(getOwner());
        arrow.setBaseDamage(ARROW_DAMAGE);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        arrow.shoot(heading.x, heading.y, heading.z, 2, 4);
        server.addFreshEntity(arrow);
        server.playSound(null, blockPosition(), SoundEvents.ARROW_SHOOT, SoundSource.PLAYERS, 0.5F,
                0.9F + random.nextFloat() * 0.3F);
        if (tickCount >= ARROW_STORM_TICKS) {
            discard();
        }
    }

    private void whirlwindTick(@Nullable ServerLevel server, float radius) {
        if (server == null) {
            for (int i = 0; i < 4; i++) {
                double height = random.nextDouble() * 2.5;
                double angle = tickCount * 0.9 + i * Mth.HALF_PI + height;
                double width = 0.3 + height * 0.4;
                level().addParticle(ParticleTypes.CLOUD, getX() + Math.cos(angle) * width, getY() + height,
                        getZ() + Math.sin(angle) * width, 0, 0.02, 0);
            }
        } else {
            if (tickCount == 1) {
                server.playSound(null, blockPosition(), ModSounds.WHIRLWIND.get(), SoundSource.PLAYERS, 1, 1);
            }
            Vec3 motion = getDeltaMovement();
            for (Entity target : server.getEntities(this, getBoundingBox().inflate(radius, 1, radius))) {
                if (!target.is(getOwner()) && target.isPushable() || target.getType() == EntityType.ITEM) {
                    target.setDeltaMovement(motion.x, Math.max(target.getDeltaMovement().y, 0.25), motion.z);
                    target.hurtMarked = true;
                    target.resetFallDistance();
                }
            }
            if (tickCount >= WHIRLWIND_TICKS) {
                discard();
                return;
            }
        }
        setPos(position().add(getDeltaMovement()));
    }

    private Iterable<LivingEntity> targets(ServerLevel level, float radius) {
        return level.getEntitiesOfClass(LivingEntity.class, getBoundingBox().inflate(radius), target ->
                target.isAlive() && !target.isSpectator() && target.distanceToSqr(this) <= radius * radius
                        && !(sparesOwner && target == getOwner()));
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    /** These last a few seconds at most, so they are simply lost when the world closes. */
    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
