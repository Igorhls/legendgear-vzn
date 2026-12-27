package dev.legendgear.item;

import dev.legendgear.block.MysticShrubBlock;
import dev.legendgear.registry.ModDataMaps;
import dev.legendgear.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.monster.Creeper;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Turns blocks into their counterparts, and does strange things to creatures. */
public class MagicPowderItem extends Item {
    private static final int BABY_AGE = -20 * 300;

    public MagicPowderItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState result = transform(level, level.getBlockState(pos));
        if (result == null) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel serverLevel) {
            level.setBlockAndUpdate(pos, result);
            playEffects(serverLevel, Vec3.atCenterOf(pos));
            if (context.getPlayer() != null) {
                context.getItemInHand().consume(1, context.getPlayer());
            } else {
                context.getItemInHand().shrink(1);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** What the powder makes of a block, or null if nothing. */
    @Nullable
    private static BlockState transform(Level level, BlockState state) {
        if (state.getBlock() instanceof MysticShrubBlock) {
            return state.getValue(MysticShrubBlock.STAGE) == MysticShrubBlock.Stage.CUT
                    ? state.setValue(MysticShrubBlock.STAGE, MysticShrubBlock.stageFor(level)) : null;
        }
        Block result = state.getBlockHolder().getData(ModDataMaps.MAGIC_POWDER);
        return result == null ? null : result.withPropertiesOf(state);
    }

    @Override
    public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target,
            InteractionHand hand) {
        if (!canAffect(target)) {
            return InteractionResult.PASS;
        }
        if (player.level() instanceof ServerLevel level) {
            affect(target);
            playEffects(level, target.getBoundingBox().getCenter());
            stack.consume(1, player);
        }
        return InteractionResult.sidedSuccess(player.level().isClientSide);
    }

    private static boolean canAffect(LivingEntity target) {
        return target instanceof AgeableMob || target instanceof Creeper creeper && !creeper.isPowered()
                || target instanceof Zombie zombie && canSwapHat(zombie.getItemBySlot(EquipmentSlot.HEAD));
    }

    private static boolean canSwapHat(ItemStack hat) {
        return hat.isEmpty() || hat.is(Items.CARVED_PUMPKIN) || hat.is(Items.MELON);
    }

    private static void affect(LivingEntity target) {
        if (target instanceof Sheep sheep) {
            sheep.setColor(DyeColor.byId(target.getRandom().nextInt(16)));
        }
        if (target instanceof AgeableMob animal) {
            animal.setAge(animal.isBaby() ? 0 : BABY_AGE);
        } else if (target instanceof Creeper creeper) {
            creeper.getEntityData().set(Creeper.DATA_IS_POWERED, true);
        } else if (target instanceof Mob zombie) {
            boolean pumpkin = zombie.getItemBySlot(EquipmentSlot.HEAD).is(Items.CARVED_PUMPKIN);
            zombie.setItemSlot(EquipmentSlot.HEAD, new ItemStack(pumpkin ? Items.MELON : Items.CARVED_PUMPKIN));
        }
    }

    private static void playEffects(ServerLevel level, Vec3 pos) {
        level.sendParticles(ParticleTypes.EXPLOSION, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
        level.sendParticles(ParticleTypes.END_ROD, pos.x, pos.y, pos.z, 20, 0.4, 0.4, 0.4, 0.02);
        level.playSound(null, BlockPos.containing(pos), ModSounds.SPRINKLE.get(), SoundSource.PLAYERS, 0.2F, 1);
        level.playSound(null, BlockPos.containing(pos), ModSounds.TRANSFORM.get(), SoundSource.PLAYERS, 1,
                0.7F + level.random.nextFloat() * 0.5F);
    }
}
