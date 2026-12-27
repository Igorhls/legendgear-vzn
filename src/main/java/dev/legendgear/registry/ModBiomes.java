package dev.legendgear.registry;

import dev.legendgear.LegendGear;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;

public final class ModBiomes {
    public static final ResourceKey<Biome> STAR_FIELD =
            ResourceKey.create(Registries.BIOME, LegendGear.id("star_field"));
    /** Where the night sky gives away its stars faster. */
    public static final TagKey<Biome> FREQUENT_STARFALL =
            TagKey.create(Registries.BIOME, LegendGear.id("frequent_starfall"));

    private ModBiomes() {}
}
