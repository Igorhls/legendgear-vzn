package dev.legendgear.registry;

import com.mojang.serialization.MapCodec;
import dev.legendgear.Config;
import dev.legendgear.LegendGear;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraft.world.level.storage.loot.predicates.LootItemConditionType;
import net.neoforged.neoforge.common.conditions.ICondition;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Lets packs that already have a quiver leave ours out of recipes and loot. */
public enum QuiverEnabled implements ICondition, LootItemCondition {
    INSTANCE;

    public static final DeferredRegister<MapCodec<? extends ICondition>> CONDITIONS =
            DeferredRegister.create(NeoForgeRegistries.Keys.CONDITION_CODECS, LegendGear.MOD_ID);
    public static final DeferredRegister<LootItemConditionType> LOOT_CONDITIONS =
            DeferredRegister.create(Registries.LOOT_CONDITION_TYPE, LegendGear.MOD_ID);

    private static final MapCodec<QuiverEnabled> CODEC = MapCodec.unit(INSTANCE);
    private static final DeferredHolder<LootItemConditionType, LootItemConditionType> LOOT_TYPE =
            LOOT_CONDITIONS.register("quiver_enabled", () -> new LootItemConditionType(CODEC));

    static {
        CONDITIONS.register("quiver_enabled", () -> CODEC);
    }

    @Override
    public boolean test(IContext context) {
        return Config.ENABLE_QUIVER.get();
    }

    @Override
    public boolean test(LootContext context) {
        return Config.ENABLE_QUIVER.get();
    }

    @Override
    public MapCodec<? extends ICondition> codec() {
        return CODEC;
    }

    @Override
    public LootItemConditionType getType() {
        return LOOT_TYPE.get();
    }
}
