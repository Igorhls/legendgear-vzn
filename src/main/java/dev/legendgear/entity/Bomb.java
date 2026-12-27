package dev.legendgear.entity;

import dev.legendgear.Config;
import dev.legendgear.block.Harvestable;
import dev.legendgear.registry.ModEntities;
import dev.legendgear.registry.ModItems;
import dev.legendgear.registry.ModTags;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.ItemSupplier;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.TntBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** A lit bomb. It rolls, chains with other bombs, and can be carried by an arrow. */
public class Bomb extends Projectile implements ItemSupplier {
    public static final int LONG_FUSE = 80;
    public static final int SHORT_FUSE = 10;
    public static final float THROW_SPEED = 0.5F;
    private static final EntityDataAccessor<Integer> FUSE =
            SynchedEntityData.defineId(Bomb.class, EntityDataSerializers.INT);
    private static final double GRAVITY = 0.04;
    private static final double BLAST_RADIUS = 3.5;
    private static final double KNOCKBACK = 4;
    private static final double MIN_LAUNCH = 0.6;
    private static final int FLASH_START = 30;

    private boolean onArrow;

    public Bomb(EntityType<? extends Bomb> type, Level level) {
        super(type, level);
    }

    public Bomb(Level level, double x, double y, double z, int fuse) {
        this(ModEntities.BOMB.get(), level);
        setPos(x, y, z);
        setFuse(fuse);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FUSE, LONG_FUSE);
    }

    public int getFuse() {
        return entityData.get(FUSE);
    }

    public void setFuse(int fuse) {
        entityData.set(FUSE, fuse);
    }

    /** Whether to draw the white-hot texture: a slow pulse that becomes frantic near the end. */
    public boolean isFlashing() {
        int fuse = getFuse();
        return fuse < FLASH_START ? fuse % 4 < 2 : fuse % 20 < 5;
    }

    public void attachTo(AbstractArrow arrow) {
        onArrow = startRiding(arrow, true);
        arrow.setDeltaMovement(arrow.getDeltaMovement().scale(0.6));
    }

    @Override
    public void tick() {
        super.tick();
        if (!isPassenger()) {
            setDeltaMovement(getDeltaMovement().add(0, -GRAVITY, 0));
            move(MoverType.SELF, getDeltaMovement());
            setDeltaMovement(getDeltaMovement().scale(onGround() ? 0.7 : 0.98));
        }
        if (level() instanceof ServerLevel level) {
            serverTick(level);
        } else {
            level().addParticle(ParticleTypes.SMOKE, getX(), getY(0.9), getZ(), 0, 0.02, 0);
        }
    }

    private void serverTick(ServerLevel level) {
        if (isInWater()) {
            level.playSound(null, blockPosition(), SoundEvents.FIRE_EXTINGUISH, SoundSource.NEUTRAL, 0.5F, 1.5F);
            spawnAtLocation(ModItems.BOMB);
            discard();
            return;
        }
        int fuse = getFuse() - 1;
        setFuse(fuse);
        boolean arrowStopped = onArrow && !(getVehicle() instanceof AbstractArrow arrow && !arrow.inGround);
        if (fuse <= 0 || isOnFire() || arrowStopped) {
            discard();
            explode(level, position().add(0, getBbHeight() / 2, 0), this, getOwner());
        }
    }

    /** Hurts and launches what is near, breaks only fragile blocks, and sets off other bombs. */
    public static void explode(ServerLevel level, Vec3 center, Entity bomb, Entity thrower) {
        level.playSound(null, BlockPos.containing(center), SoundEvents.GENERIC_EXPLODE.value(), SoundSource.NEUTRAL,
                2, 1.2F + level.random.nextFloat() * 0.2F);
        level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z, 6, 0.8, 0.8, 0.8, 0);
        level.sendParticles(ParticleTypes.LARGE_SMOKE, center.x, center.y, center.z, 20, 0.6, 0.6, 0.6, 0.05);

        for (Entity target : level.getEntities(bomb, AABB.ofSize(center, 0, 0, 0).inflate(BLAST_RADIUS))) {
            Vec3 offset = target.getBoundingBox().getCenter().subtract(center);
            double distance = offset.length();
            if (distance > BLAST_RADIUS || target.isSpectator()) {
                continue;
            }
            if (target instanceof Bomb other) {
                if (other.getFuse() <= SHORT_FUSE) {
                    continue;
                }
                other.setFuse(SHORT_FUSE);
            } else if (target instanceof LivingEntity) {
                target.hurt(level.damageSources().explosion(bomb, thrower), Config.BOMB_DAMAGE.get());
            } else if (!target.isPushable() && !(target instanceof net.minecraft.world.entity.item.ItemEntity)) {
                continue;
            }
            if (target instanceof Player player && player.getAbilities().flying) {
                continue;
            }
            Vec3 push = offset.normalize().scale(KNOCKBACK / (2 + distance));
            target.setDeltaMovement(target.getDeltaMovement().add(push.x, Math.max(push.y, MIN_LAUNCH), push.z));
            target.hurtMarked = true;
            target.resetFallDistance();
        }

        BlockPos origin = BlockPos.containing(center);
        for (BlockPos pos : BlockPos.betweenClosed(origin.offset(-1, -1, -1), origin.offset(1, 1, 1))) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof Harvestable plant) {
                plant.harvest(level, pos.immutable(), state, thrower);
            } else if (state.is(ModTags.BOMBABLE) && Config.BOMBS_BREAK_BLOCKS.get() && mayBreak(level, thrower, pos)) {
                if (state.getBlock() instanceof TntBlock) {
                    state.onCaughtFire(level, pos, null, thrower instanceof LivingEntity living ? living : null);
                    level.setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
                } else {
                    level.destroyBlock(pos, true, thrower);
                }
            }
        }
    }

    /** Respects spawn protection and adventure mode for bombs thrown by players. */
    static boolean mayBreak(ServerLevel level, Entity owner, BlockPos pos) {
        return !(owner instanceof Player player) || player.mayInteract(level, pos) && player.mayBuild();
    }

    @Override
    public ItemStack getItem() {
        return ModItems.BOMB.toStack();
    }

    @Override
    public boolean isPickable() {
        return !isPassenger();
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("fuse", getFuse());
        tag.putBoolean("on_arrow", onArrow);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        setFuse(Mth.clamp(tag.getInt("fuse"), 1, LONG_FUSE));
        onArrow = tag.getBoolean("on_arrow");
    }
}
