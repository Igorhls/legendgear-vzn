package dev.legendgear.entity;

import dev.legendgear.block.StarbeamTorchBlock;
import dev.legendgear.registry.ModEntities;
import dev.legendgear.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The star a player rides between starbeam torches. It keeps heading for whichever torch is best aligned. */
public class GrindStar extends Entity {
    private static final EntityDataAccessor<BlockPos> FROM =
            SynchedEntityData.defineId(GrindStar.class, EntityDataSerializers.BLOCK_POS);
    private static final EntityDataAccessor<BlockPos> TO =
            SynchedEntityData.defineId(GrindStar.class, EntityDataSerializers.BLOCK_POS);

    private static final int LINK_DISTANCE = 6;
    private static final double MIN_ALIGNMENT = 0.8;
    private static final double MIN_SPEED = 0.02;
    private static final double START_SPEED = 0.3;
    private static final double MAX_SPEED = 1;
    private static final double DRAG = 0.002;
    private static final double SLOPE = 0.02;
    private static final double SNEAKING_SLOPE = 0.06;
    private static final double JUMP_BOOST = 0.5;

    private double speed = START_SPEED;
    private int lerpSteps;
    private Vec3 lerpTarget = Vec3.ZERO;

    public GrindStar(EntityType<? extends GrindStar> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    /** Called when an entity touches a torch. Players board by falling onto it while sneaking. */
    public static void tryBoard(Level level, BlockPos torch, Entity entity) {
        if (level.isClientSide || !(entity instanceof Player player) || player.isPassenger()
                || !player.isShiftKeyDown() || player.fallDistance <= 0.1F || player.isSpectator()) {
            return;
        }
        BlockPos next = nextTorch(level, torch, player.getLookAngle(), 0);
        if (next == null) {
            return;
        }
        GrindStar star = new GrindStar(ModEntities.GRIND_STAR.get(), level);
        star.setPos(node(torch));
        star.entityData.set(FROM, torch.immutable());
        star.entityData.set(TO, next);
        star.speed = Math.min(MAX_SPEED, Math.max(START_SPEED, player.getKnownMovement().dot(star.direction())));
        level.addFreshEntity(star);
        player.startRiding(star, true);
        player.resetFallDistance();
    }

    @Nullable
    private static BlockPos nextTorch(Level level, BlockPos from, Vec3 direction, double minAlignment) {
        Vec3 start = node(from);
        BlockPos best = null;
        double bestAlignment = minAlignment;
        double bestDistance = Double.MAX_VALUE;
        for (BlockPos pos : BlockPos.withinManhattan(from, LINK_DISTANCE, LINK_DISTANCE, LINK_DISTANCE)) {
            if (pos.equals(from) || !isTorch(level, pos)) {
                continue;
            }
            Vec3 path = node(pos).subtract(start);
            double alignment = direction.dot(path.normalize());
            double distance = path.length();
            // Among torches in a straight line, the nearest one comes first.
            boolean better = alignment > bestAlignment + 1.0E-4
                    || best != null && alignment > bestAlignment - 1.0E-4 && distance < bestDistance;
            if (better && hasClearPath(level, start, node(pos))) {
                best = pos.immutable();
                bestAlignment = alignment;
                bestDistance = distance;
            }
        }
        return best;
    }

    private static boolean hasClearPath(Level level, Vec3 start, Vec3 end) {
        return level.clip(new ClipContext(start, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE,
                net.minecraft.world.phys.shapes.CollisionContext.empty())).getType() == HitResult.Type.MISS;
    }

    private static boolean isTorch(Level level, BlockPos pos) {
        var block = level.getBlockState(pos).getBlock();
        return block instanceof StarbeamTorchBlock || block instanceof StarbeamTorchBlock.Wall;
    }

    /** The point of a torch that the line passes through. */
    public static Vec3 node(BlockPos torch) {
        return Vec3.atCenterOf(torch).add(0, 1 / 16.0, 0);
    }

    public BlockPos from() {
        return entityData.get(FROM);
    }

    public BlockPos to() {
        return entityData.get(TO);
    }

    private Vec3 direction() {
        return node(to()).subtract(node(from())).normalize();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(FROM, BlockPos.ZERO);
        builder.define(TO, BlockPos.ZERO);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide) {
            if (lerpSteps > 0) {
                setPos(position().add(lerpTarget.subtract(position()).scale(1.0 / lerpSteps--)));
            }
            level().addParticle(ParticleTypes.END_ROD, getX(), getY(), getZ(), random.nextGaussian() * 0.1,
                    random.nextGaussian() * 0.1, random.nextGaussian() * 0.1);
            return;
        }
        if (!(getFirstPassenger() instanceof LivingEntity rider)) {
            discard();
            return;
        }
        rider.resetFallDistance();
        Vec3 direction = direction();
        if (!isTorch(level(), from()) || !isTorch(level(), to())) {
            release(rider, direction.scale(speed));
            return;
        }
        if (rider.jumping) {
            release(rider, direction.scale(speed).add(0, JUMP_BOOST, 0));
            return;
        }
        speed -= direction.y * (rider.isShiftKeyDown() ? SNEAKING_SLOPE : SLOPE) + DRAG;
        if (speed < MIN_SPEED) {
            release(rider, Vec3.ZERO);
            return;
        }
        speed = Math.min(speed, MAX_SPEED);

        Vec3 position = position().add(direction.scale(speed));
        double overshoot = position.subtract(node(to())).dot(direction);
        if (overshoot >= 0) {
            BlockPos next = nextTorch(level(), to(), direction, MIN_ALIGNMENT);
            if (next == null) {
                setPos(position);
                release(rider, direction.scale(speed));
                return;
            }
            entityData.set(FROM, to());
            entityData.set(TO, next);
            position = node(from()).add(direction().scale(overshoot));
        }
        setPos(position);
        if (tickCount % 5 == 0) {
            float pitch = 0.5F + (float) ((speed - MIN_SPEED) / (MAX_SPEED - MIN_SPEED)) * 1.5F;
            level().playSound(null, blockPosition(), ModSounds.GRIND.get(), SoundSource.PLAYERS, 0.3F, pitch);
        }
    }

    private void release(LivingEntity rider, Vec3 velocity) {
        discard();
        rider.setDeltaMovement(velocity);
        rider.hurtMarked = true;
        rider.resetFallDistance();
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return passenger.position().add(0, 0.1, 0);
    }

    @Override
    public boolean shouldRiderSit() {
        return false;
    }

    @Override
    public void lerpTo(double x, double y, double z, float yRot, float xRot, int steps) {
        lerpTarget = new Vec3(x, y, z);
        lerpSteps = 2;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {}

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {}
}
