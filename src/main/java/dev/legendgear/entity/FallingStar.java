package dev.legendgear.entity;

import dev.legendgear.Config;
import dev.legendgear.registry.ModAttachments;
import dev.legendgear.registry.ModEntities;
import dev.legendgear.registry.ModItems;
import dev.legendgear.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;

/** Falls from the sky, lands with a blast, then twinkles until a player catches it or it fades into stardust. */
public class FallingStar extends Entity {
    private static final EntityDataAccessor<Boolean> LANDED =
            SynchedEntityData.defineId(FallingStar.class, EntityDataSerializers.BOOLEAN);
    /** Remaining fraction of the star's life, from 1 to 0. */
    private static final EntityDataAccessor<Float> BRIGHTNESS =
            SynchedEntityData.defineId(FallingStar.class, EntityDataSerializers.FLOAT);

    private static final double SPAWN_HEIGHT = 150;
    private static final double SPAWN_DISTANCE = 48;
    private static final double GRAVITY = 0.05;
    private static final int BEAM_FADE_TICKS = 10;
    private static final int BEAM_HEIGHT = 30;
    private static final int CATCH_XP = 15;
    private static final int FADE_XP = 5;

    private int landedTicks;

    public FallingStar(EntityType<? extends FallingStar> type, Level level) {
        super(type, level);
    }

    /** Drops a star from high above a random point around the player. */
    public static void spawnNear(ServerPlayer player) {
        ServerLevel level = player.serverLevel();
        FallingStar star = new FallingStar(ModEntities.FALLING_STAR.get(), level);
        double angle = level.random.nextDouble() * Math.PI * 2;
        star.setPos(player.getX() + Math.cos(angle) * SPAWN_DISTANCE, player.getY() + SPAWN_HEIGHT,
                player.getZ() + Math.sin(angle) * SPAWN_DISTANCE);
        level.addFreshEntity(star);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LANDED, false);
        builder.define(BRIGHTNESS, 1.0F);
    }

    @Override
    public void tick() {
        super.tick();
        setDeltaMovement(getDeltaMovement().add(0, -GRAVITY, 0));
        move(MoverType.SELF, getDeltaMovement());

        boolean inWater = level().getFluidState(BlockPos.containing(getX(), getY() - 0.25, getZ())).is(FluidTags.WATER);
        if (inWater) {
            setDeltaMovement(getDeltaMovement().add(0, 0.2, 0).scale(0.9));
        }

        if (level() instanceof ServerLevel serverLevel) {
            serverTick(serverLevel, inWater);
        } else {
            clientTick();
        }
    }

    private void serverTick(ServerLevel level, boolean inWater) {
        if (!hasLanded()) {
            if (tickCount == 2) {
                level.playSound(null, getX(), getY(), getZ(), ModSounds.STAR_FALL.get(), SoundSource.AMBIENT, 100.0F, 1.0F);
            }
            if (inWater || horizontalCollision || verticalCollision) {
                land(level, inWater);
            }
            return;
        }

        int fadeTicks = Config.STAR_FADE_TICKS.get();
        int remaining = fadeTicks - ++landedTicks;
        if (remaining <= 0) {
            spawnAtLocation(ModItems.STARDUST);
            dropExperience(level, FADE_XP);
            discard();
            return;
        }
        // Syncing every tick would be wasteful; the renderer does not need more than this.
        if (landedTicks % 5 == 0) {
            entityData.set(BRIGHTNESS, (float) remaining / fadeTicks);
        }
        if (remaining % 25 == 0) {
            level.playSound(null, getX(), getY(), getZ(), ModSounds.STAR_TWINKLE.get(), SoundSource.AMBIENT, 2.0F, 1.0F);
        }
    }

    private void land(ServerLevel level, boolean inWater) {
        entityData.set(LANDED, true);
        float power = Config.STAR_IMPACT_POWER.get().floatValue();
        if (power > 0) {
            level.explode(this, getX(), getY(), getZ(), power, Level.ExplosionInteraction.NONE);
        }
        level.sendParticles(ParticleTypes.END_ROD, getX(), getY(0.5), getZ(), 60, 0.2, 0.2, 0.2, 0.25);
        if (inWater) {
            level.playSound(null, getX(), getY(), getZ(), SoundEvents.GENERIC_SPLASH, SoundSource.AMBIENT, 10.0F, 1.0F);
        }
    }

    private void clientTick() {
        if (hasLanded()) {
            landedTicks++;
        }
        if (!hasLanded() || random.nextInt(4) == 0) {
            level().addParticle(ParticleTypes.END_ROD, getRandomX(1.0), getRandomY(), getRandomZ(1.0),
                    random.nextGaussian() * 0.03, random.nextGaussian() * 0.03, random.nextGaussian() * 0.03);
        }
    }

    @Override
    public void playerTouch(Player player) {
        if (!(level() instanceof ServerLevel level) || isRemoved() || !player.addItem(ModItems.STAR_PIECE.toStack())) {
            return;
        }
        player.getData(ModAttachments.STAR_STATS).addStarCollected();
        level.playSound(null, player.blockPosition(), ModSounds.STAR_CAUGHT.get(), SoundSource.PLAYERS, 2.0F, 1.0F);
        dropExperience(level, CATCH_XP);
        player.take(this, 1);
        discard();
    }

    /** Spawns single-point orbs, so that catching a star feels like a shower of experience. */
    private void dropExperience(ServerLevel level, int amount) {
        for (int i = 0; i < amount; i++) {
            level.addFreshEntity(new ExperienceOrb(level, getX(), getY(), getZ(), 1));
        }
    }

    public boolean hasLanded() {
        return entityData.get(LANDED);
    }

    public float brightness() {
        return entityData.get(BRIGHTNESS);
    }

    /** Scale of the light beam: full while falling, then quickly shrinking to 0 after landing. */
    public float beamScale(float partialTick) {
        return hasLanded() ? Mth.clamp(1 - (landedTicks + partialTick) / BEAM_FADE_TICKS, 0, 1) : 1;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        landedTicks = tag.getInt("landed_ticks");
        entityData.set(LANDED, tag.getBoolean("landed"));
        if (hasLanded()) {
            entityData.set(BRIGHTNESS, Mth.clamp(1 - (float) landedTicks / Config.STAR_FADE_TICKS.get(), 0, 1));
        }
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        tag.putBoolean("landed", hasLanded());
        tag.putInt("landed_ticks", landedTicks);
    }

    @Override
    public boolean shouldRenderAtSqrDistance(double distance) {
        return distance < 256 * 256;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(1.5).expandTowards(0, BEAM_HEIGHT, 0);
    }
}
