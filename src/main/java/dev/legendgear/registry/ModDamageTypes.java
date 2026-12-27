package dev.legendgear.registry;

import dev.legendgear.LegendGear;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

public final class ModDamageTypes {
    public static final ResourceKey<DamageType> CALTROPS = key("caltrops");
    public static final ResourceKey<DamageType> QUAKE = key("quake");
    public static final ResourceKey<DamageType> FIREBLAST = key("fireblast");
    public static final ResourceKey<DamageType> BLAST_SHELL = key("blast_shell");
    public static final ResourceKey<DamageType> TWINKLE_SPELL = key("twinkle_spell");
    public static final ResourceKey<DamageType> FIRE_SPELL = key("fire_spell");
    public static final ResourceKey<DamageType> ZAP_SPELL = key("zap_spell");
    public static final ResourceKey<DamageType> ICE_SPELL = key("ice_spell");

    public static DamageSource source(Level level, ResourceKey<DamageType> type, @Nullable Entity direct,
            @Nullable Entity cause) {
        return new DamageSource(level.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(type),
                direct, cause);
    }

    private static ResourceKey<DamageType> key(String name) {
        return ResourceKey.create(Registries.DAMAGE_TYPE, LegendGear.id(name));
    }

    private ModDamageTypes() {}
}
