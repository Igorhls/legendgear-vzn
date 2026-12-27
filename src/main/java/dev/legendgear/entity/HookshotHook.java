package dev.legendgear.entity;

import dev.legendgear.item.HookshotItem;
import dev.legendgear.registry.ModEntities;
import dev.legendgear.registry.ModTags;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** The tip of the hookshot. Exists only while its owner keeps using the item. */
public class HookshotHook extends Projectile {
    private static final EntityDataAccessor<Boolean> LATCHED =
            SynchedEntityData.defineId(HookshotHook.class, EntityDataSerializers.BOOLEAN);
    private static final float SPEED = 1.5F;
    private static final int TRAVEL_TICKS = 15;
    private static final double PULL_SPEED = 1;
    private static final double ARRIVAL_DISTANCE = 1.2;

    private boolean returning;

    public HookshotHook(EntityType<? extends HookshotHook> type, Level level) {
        super(type, level);
    }

    public HookshotHook(Player owner) {
        this(ModEntities.HOOKSHOT_HOOK.get(), owner.level());
        setOwner(owner);
        setPos(owner.getX(), owner.getEyeY() - 0.1, owner.getZ());
        shootFromRotation(owner, owner.getXRot(), owner.getYRot(), 0, SPEED, 0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(LATCHED, false);
    }

    public boolean isLatched() {
        return entityData.get(LATCHED);
    }

    @Override
    public void tick() {
        super.tick();
        Entity owner = getOwner();
        if (!level().isClientSide && !(owner instanceof Player player && player.isAlive()
                && player.level() == level() && player.getUseItem().getItem() instanceof HookshotItem)) {
            discard();
            return;
        }
        if (isLatched()) {
            if (owner instanceof Player player) {
                pull(player);
            }
            return;
        }
        if (level().isClientSide) {
            // Wait at the wall for the server's verdict instead of flying through it.
            BlockHitResult wall = nextHit();
            setPos(wall.getLocation());
            if (wall.getType() != HitResult.Type.MISS) {
                setDeltaMovement(Vec3.ZERO);
            }
            return;
        }
        if (returning) {
            Vec3 path = owner.getEyePosition().subtract(position());
            if (path.length() < SPEED) {
                discard();
                return;
            }
            setDeltaMovement(path.normalize().scale(SPEED));
        } else {
            BlockHitResult hit = nextHit();
            if (hit.getType() != HitResult.Type.MISS) {
                strike(hit);
                return;
            }
            returning = tickCount >= TRAVEL_TICKS;
        }
        setPos(position().add(getDeltaMovement()));
    }

    private BlockHitResult nextHit() {
        return level().clip(new ClipContext(position(), position().add(getDeltaMovement()),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, this));
    }

    private void strike(BlockHitResult hit) {
        boolean grabbed = level().getBlockState(hit.getBlockPos()).is(ModTags.HOOKSHOT_GRABS);
        setPos(hit.getLocation());
        setDeltaMovement(Vec3.ZERO);
        entityData.set(LATCHED, grabbed);
        returning = !grabbed;
        level().playSound(null, hit.getBlockPos(), grabbed ? SoundEvents.ARROW_HIT : SoundEvents.CHAIN_HIT,
                SoundSource.PLAYERS, 1, grabbed ? 0.8F : 1.5F);
    }

    /** Players control their own movement, so the pull happens on the owner's client. */
    private void pull(Player player) {
        player.resetFallDistance();
        if (player instanceof ServerPlayer serverPlayer) {
            serverPlayer.connection.aboveGroundTickCount = 0;
        } else if (player.isLocalPlayer()) {
            Vec3 path = position().subtract(player.getBoundingBox().getCenter());
            player.setDeltaMovement(path.length() < ARRIVAL_DISTANCE
                    ? Vec3.ZERO : path.normalize().scale(Math.min(PULL_SPEED, path.length())));
        }
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}

    @Override
    public AABB getBoundingBoxForCulling() {
        Entity owner = getOwner();
        return owner == null ? getBoundingBox() : getBoundingBox().minmax(owner.getBoundingBox());
    }
}
