package dev.legendgear.block;

import dev.legendgear.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** Only fades the beam in and out on the client; nothing is saved. */
public class SkybeamBlockEntity extends BlockEntity {
    private static final int FADE_TICKS = 10;

    private int power;
    private int previousPower;

    public SkybeamBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SKYBEAM.get(), pos, state);
    }

    static void clientTick(Level level, BlockPos pos, BlockState state, SkybeamBlockEntity beam) {
        beam.previousPower = beam.power;
        beam.power = Mth.clamp(beam.power + (state.getValue(SkybeamBlock.POWERED) ? 1 : -1), 0, FADE_TICKS);
    }

    /** From 0 (off) to 1 (full beam). */
    public float power(float partialTick) {
        return Mth.lerp(partialTick, previousPower, power) / FADE_TICKS;
    }
}
