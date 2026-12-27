package dev.legendgear.registry;

import dev.legendgear.LegendGear;
import dev.legendgear.world.BombFlowerFeature;
import dev.legendgear.world.ShrubPatchFeature;
import dev.legendgear.world.StarCraterFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModFeatures {
    public static final DeferredRegister<Feature<?>> FEATURES =
            DeferredRegister.create(Registries.FEATURE, LegendGear.MOD_ID);

    public static final DeferredHolder<Feature<?>, ShrubPatchFeature> SHRUB_PATCH =
            FEATURES.register("shrub_patch", () -> new ShrubPatchFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, BombFlowerFeature> BOMB_FLOWERS =
            FEATURES.register("bomb_flowers", () -> new BombFlowerFeature(NoneFeatureConfiguration.CODEC));
    public static final DeferredHolder<Feature<?>, StarCraterFeature> STAR_CRATER =
            FEATURES.register("star_crater", () -> new StarCraterFeature(NoneFeatureConfiguration.CODEC));

    private ModFeatures() {}
}
