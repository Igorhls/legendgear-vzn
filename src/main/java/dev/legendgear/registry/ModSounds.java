package dev.legendgear.registry;

import dev.legendgear.LegendGear;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModSounds {
    public static final DeferredRegister<SoundEvent> SOUNDS =
            DeferredRegister.create(Registries.SOUND_EVENT, LegendGear.MOD_ID);

    public static final DeferredHolder<SoundEvent, SoundEvent> EMERALD_SMALL = sound("emerald_small");
    public static final DeferredHolder<SoundEvent, SoundEvent> EMERALD_MEDIUM = sound("emerald_medium");
    public static final DeferredHolder<SoundEvent, SoundEvent> EMERALD_LARGE = sound("emerald_large");
    public static final DeferredHolder<SoundEvent, SoundEvent> HEART = sound("heart");
    public static final DeferredHolder<SoundEvent, SoundEvent> STAR_FALL = sound("star_fall");
    public static final DeferredHolder<SoundEvent, SoundEvent> STAR_TWINKLE = sound("star_twinkle");
    public static final DeferredHolder<SoundEvent, SoundEvent> STAR_CAUGHT = sound("star_caught");
    public static final DeferredHolder<SoundEvent, SoundEvent> INFUSE_START = sound("infuse_start");
    public static final DeferredHolder<SoundEvent, SoundEvent> INFUSE_FINISH = sound("infuse_finish");

    public static final DeferredHolder<SoundEvent, SoundEvent> BOOMERANG = sound("boomerang");
    public static final DeferredHolder<SoundEvent, SoundEvent> MEDALLION_CHARGING = sound("medallion_charging");
    public static final DeferredHolder<SoundEvent, SoundEvent> MEDALLION_CHARGED = sound("medallion_charged");
    public static final DeferredHolder<SoundEvent, SoundEvent> MIRROR = sound("mirror");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPRINKLE = sound("sprinkle");
    public static final DeferredHolder<SoundEvent, SoundEvent> TRANSFORM = sound("transform");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORD_TAKE = sound("sword_take");
    public static final DeferredHolder<SoundEvent, SoundEvent> SWORD_PLACE = sound("sword_place");
    public static final DeferredHolder<SoundEvent, SoundEvent> UNCHAIN = sound("unchain");
    public static final DeferredHolder<SoundEvent, SoundEvent> LIFT = sound("lift");
    public static final DeferredHolder<SoundEvent, SoundEvent> THROW = sound("throw");
    public static final DeferredHolder<SoundEvent, SoundEvent> REPEL = sound("repel");
    public static final DeferredHolder<SoundEvent, SoundEvent> WHIRLWIND = sound("whirlwind");
    public static final DeferredHolder<SoundEvent, SoundEvent> FIRE_BUILD = sound("fire_build");
    public static final DeferredHolder<SoundEvent, SoundEvent> FLUTE_ATTACK = sound("flute_attack");
    public static final DeferredHolder<SoundEvent, SoundEvent> FLUTE_SUSTAIN = sound("flute_sustain");
    public static final DeferredHolder<SoundEvent, SoundEvent> GRIND = sound("grind");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPEED_BOOST = sound("speed_boost");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPELL_CHARGE = sound("spell_charge");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPELL_CRIT = sound("spell_crit");
    public static final DeferredHolder<SoundEvent, SoundEvent> SPELL_TWINKLE = sound("spell_twinkle");
    public static final DeferredHolder<SoundEvent, SoundEvent> STARGLASS_CRIT = sound("starglass_crit");
    public static final DeferredHolder<SoundEvent, SoundEvent> CALTROPS_LAND = sound("caltrops_land");
    public static final DeferredHolder<SoundEvent, SoundEvent> CALTROPS_TAP = sound("caltrops_tap");

    private static DeferredHolder<SoundEvent, SoundEvent> sound(String name) {
        return SOUNDS.register(name, SoundEvent::createVariableRangeEvent);
    }

    private ModSounds() {}
}
