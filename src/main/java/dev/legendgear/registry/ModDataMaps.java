package dev.legendgear.registry;

import com.mojang.serialization.Codec;
import dev.legendgear.LegendGear;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.block.Block;
import net.neoforged.neoforge.registries.datamaps.DataMapType;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;

public final class ModDataMaps {
    private static final Codec<Block> BLOCK = BuiltInRegistries.BLOCK.byNameCodec();

    /** What magic powder turns a block into. Data packs can extend it in data_maps/block/magic_powder.json. */
    public static final DataMapType<Block, Block> MAGIC_POWDER =
            DataMapType.builder(LegendGear.id("magic_powder"), Registries.BLOCK, BLOCK).synced(BLOCK, false).build();

    public static void register(RegisterDataMapTypesEvent event) {
        event.register(MAGIC_POWDER);
    }

    private ModDataMaps() {}
}
