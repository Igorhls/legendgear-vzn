package dev.legendgear.registry;

import dev.legendgear.LegendGear;
import dev.legendgear.entity.Bomb;
import dev.legendgear.entity.Boomerang;
import dev.legendgear.entity.ElementalEffect;
import dev.legendgear.entity.FallingStar;
import dev.legendgear.entity.GrindStar;
import dev.legendgear.entity.HookshotHook;
import dev.legendgear.entity.SpellBurst;
import dev.legendgear.entity.ThrownCaltrops;
import dev.legendgear.entity.ThrownMedallion;
import dev.legendgear.entity.ThrownOrb;
import java.util.function.UnaryOperator;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, LegendGear.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<FallingStar>> FALLING_STAR = register("falling_star",
            FallingStar::new, type -> type.sized(0.5F, 1).fireImmune().clientTrackingRange(10).updateInterval(10));
    public static final DeferredHolder<EntityType<?>, EntityType<Bomb>> BOMB =
            register("bomb", Bomb::new, type -> thrown(type).sized(0.5F, 0.5F));
    public static final DeferredHolder<EntityType<?>, EntityType<Boomerang>> BOOMERANG =
            register("magic_boomerang", Boomerang::new, type -> thrown(type).sized(0.5F, 0.5F).updateInterval(1));
    public static final DeferredHolder<EntityType<?>, EntityType<HookshotHook>> HOOKSHOT_HOOK =
            register("hookshot_hook", HookshotHook::new, type -> thrown(type).updateInterval(1).noSave());
    public static final DeferredHolder<EntityType<?>, EntityType<ThrownCaltrops>> CALTROPS =
            register("caltrops", ThrownCaltrops::new, ModEntities::thrown);
    public static final DeferredHolder<EntityType<?>, EntityType<ThrownMedallion>> MEDALLION =
            register("medallion", ThrownMedallion::new, ModEntities::thrown);
    public static final DeferredHolder<EntityType<?>, EntityType<ThrownOrb>> ORB =
            register("orb", ThrownOrb::new, ModEntities::thrown);
    public static final DeferredHolder<EntityType<?>, EntityType<GrindStar>> GRIND_STAR = register("grind_star",
            GrindStar::new, type -> thrown(type).updateInterval(1).fireImmune().noSave().passengerAttachments(0.5F));
    public static final DeferredHolder<EntityType<?>, EntityType<ElementalEffect>> ELEMENTAL_EFFECT = register(
            "elemental_effect", ElementalEffect::new, type -> thrown(type).fireImmune().noSave());
    public static final DeferredHolder<EntityType<?>, EntityType<SpellBurst>> SPELL_BURST =
            register("spell_burst", SpellBurst::new, type -> thrown(type).fireImmune().noSave());

    private static <T extends Entity> DeferredHolder<EntityType<?>, EntityType<T>> register(String name,
            EntityType.EntityFactory<T> factory, UnaryOperator<EntityType.Builder<T>> settings) {
        return ENTITY_TYPES.register(name,
                () -> settings.apply(EntityType.Builder.of(factory, MobCategory.MISC)).build(name));
    }

    private static <T extends Entity> EntityType.Builder<T> thrown(EntityType.Builder<T> type) {
        return type.sized(0.25F, 0.25F).clientTrackingRange(4).updateInterval(10);
    }

    private ModEntities() {}
}
