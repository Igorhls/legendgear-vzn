package dev.legendgear.registry;

import dev.legendgear.LegendGear;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEffects {
    public static final DeferredRegister<MobEffect> EFFECTS =
            DeferredRegister.create(Registries.MOB_EFFECT, LegendGear.MOD_ID);

    /** Slowness that also stops jumping. The original did this with a negative Jump Boost, no longer possible. */
    public static final DeferredHolder<MobEffect, MobEffect> HOBBLED = EFFECTS.register("hobbled",
            id -> new Hobbled()
                    .addAttributeModifier(Attributes.MOVEMENT_SPEED, id, -0.15,
                            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
                    .addAttributeModifier(Attributes.JUMP_STRENGTH, id, -1,
                            AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    private static final class Hobbled extends MobEffect {
        Hobbled() {
            super(MobEffectCategory.HARMFUL, 0x8A8F98);
        }
    }

    private ModEffects() {}
}
