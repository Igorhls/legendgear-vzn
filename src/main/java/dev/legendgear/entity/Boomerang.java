package dev.legendgear.entity;

import dev.legendgear.Config;
import dev.legendgear.block.Harvestable;
import dev.legendgear.registry.ModEntities;
import dev.legendgear.registry.ModItems;
import dev.legendgear.registry.ModSounds;
import dev.legendgear.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Flies out, curves back through walls to its thrower, and carries along the items it touches. */
public class Boomerang extends ThrowableItemProjectile {
    public static final float SPEED = 1.5F;
    private static final int THROW_TICKS = 10;
    private static final int MAX_RETURN_TICKS = 100;
    private static final double CATCH_DISTANCE = 1.8;
    private static final double CURVE_PER_TICK = 0.007;

    /** Counts down while flying out; the boomerang returns once it is below zero. */
    private int flight = THROW_TICKS;
    private int slot = -1;

    public Boomerang(EntityType<? extends Boomerang> type, Level level) {
        super(type, level);
    }

    public Boomerang(Level level, Player owner, ItemStack stack, int slot) {
        super(ModEntities.BOOMERANG.get(), owner, level);
        this.slot = slot;
        setItem(stack);
        setNoGravity(true);
    }

    @Override
    protected Item getDefaultItem() {
        return ModItems.MAGIC_BOOMERANG.get();
    }

    public boolean isReturning() {
        return flight < 0;
    }

    @Override
    public void tick() {
        baseTick();
        Vec3 motion = getDeltaMovement();
        if (!(level() instanceof ServerLevel level)) {
            setPos(position().add(motion));
            return;
        }
        if (tickCount % 3 == 0) {
            level.playSound(null, blockPosition(), ModSounds.BOOMERANG.get(), SoundSource.PLAYERS, 0.5F, 1);
        }
        flight--;
        if (isReturning()) {
            Entity owner = getOwner();
            if (owner == null || !owner.isAlive() || owner.level() != level || flight < -MAX_RETURN_TICKS) {
                dropAsItem();
                return;
            }
            Vec3 path = owner.getEyePosition().subtract(0, 0.4, 0).subtract(position());
            if (path.length() < CATCH_DISTANCE) {
                returnTo(owner);
                return;
            }
            motion = path.normalize().scale(Math.min(SPEED, path.length())).yRot((float) (-flight * CURVE_PER_TICK));
        }
        motion = hitBlocks(level, motion);
        touchEntities(level, motion);
        setPos(position().add(motion));
        setDeltaMovement(motion);
        hasImpulse = true;
    }

    /** Breaks fragile blocks along the way. Solid ones send the boomerang back, and are ignored after that. */
    private Vec3 hitBlocks(ServerLevel level, Vec3 motion) {
        Vec3 end = position().add(motion);
        for (BlockPos pos : BlockPos.betweenClosed(blockPosition(), BlockPos.containing(end))) {
            breakFragile(level, pos.immutable());
        }
        if (isReturning()) {
            return motion;
        }
        BlockHitResult hit = level.clip(new ClipContext(position(), end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, this));
        if (hit.getType() == HitResult.Type.MISS) {
            return motion;
        }
        level.playSound(null, hit.getBlockPos(), SoundEvents.WOOD_HIT, SoundSource.PLAYERS, 1, 1.5F);
        flight = 0;
        return hit.getLocation().subtract(position()).scale(0.9);
    }

    private void breakFragile(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (!Bomb.mayBreak(level, getOwner(), pos)) {
            return;
        }
        if (state.getBlock() instanceof Harvestable plant) {
            plant.harvest(level, pos, state, getOwner());
        } else if (state.is(ModTags.BOOMERANG_BREAKS)) {
            level.destroyBlock(pos, true, getOwner());
        }
    }

    private void touchEntities(ServerLevel level, Vec3 motion) {
        for (Entity entity : level.getEntities(this, getBoundingBox().expandTowards(motion).inflate(0.5))) {
            if (entity instanceof ItemEntity || entity instanceof FallingStar star && star.hasLanded()) {
                if (entity.getVehicle() == null) {
                    entity.startRiding(this, true);
                }
            } else if (entity instanceof LivingEntity && entity != getOwner() && !entity.isSpectator()
                    && !(getOwner() instanceof Player player && entity.isAlliedTo(player))) {
                var source = damageSources().thrown(this, getOwner());
                float damage = EnchantmentHelper.modifyDamage(level, getItem(), entity, source,
                        Config.BOOMERANG_DAMAGE.get());
                if (entity.hurt(source, damage)) {
                    EnchantmentHelper.doPostAttackEffectsWithItemSource(level, entity, source, getItem());
                }
            }
        }
    }

    private void returnTo(Entity owner) {
        setPos(owner.position());
        ejectPassengers();
        if (owner instanceof Player player) {
            ItemStack stack = getItem().copy();
            if (slot >= 0 && slot < player.getInventory().getContainerSize()
                    && player.getInventory().getItem(slot).isEmpty()) {
                player.getInventory().setItem(slot, stack);
            } else if (!player.addItem(stack)) {
                player.drop(stack, false);
            }
            discard();
        } else {
            dropAsItem();
        }
    }

    private void dropAsItem() {
        ejectPassengers();
        spawnAtLocation(getItem().copy());
        discard();
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        return true;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("flight", flight);
        tag.putInt("slot", slot);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        flight = tag.getInt("flight");
        slot = tag.contains("slot") ? tag.getInt("slot") : -1;
    }
}
