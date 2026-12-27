package dev.legendgear.compat;

import com.mojang.datafixers.util.Pair;
import dev.legendgear.LegendGear;
import dev.legendgear.registry.ModBiomes;
import java.util.function.Consumer;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.Climate;
import terrablender.api.Region;
import terrablender.api.RegionType;
import terrablender.api.Regions;

/** Only touched when TerraBlender is installed. Without it the star field exists but never generates. */
public final class TerraBlenderCompat {
    /** Share of the overworld, against 10 for the game's own layout. */
    private static final int WEIGHT = 3;

    public static void register() {
        Regions.register(new StarFieldRegion());
    }

    /** A world like the usual one, except that its plains are star fields. */
    private static final class StarFieldRegion extends Region {
        StarFieldRegion() {
            super(LegendGear.id("overworld"), RegionType.OVERWORLD, WEIGHT);
        }

        @Override
        public void addBiomes(Registry<Biome> registry,
                Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> mapper) {
            addModifiedVanillaOverworldBiomes(mapper, builder -> {
                builder.replaceBiome(Biomes.PLAINS, ModBiomes.STAR_FIELD);
                builder.replaceBiome(Biomes.SUNFLOWER_PLAINS, ModBiomes.STAR_FIELD);
            });
        }
    }

    private TerraBlenderCompat() {}
}
