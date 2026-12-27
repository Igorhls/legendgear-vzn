package dev.legendgear;

import dev.legendgear.compat.TerraBlenderCompat;
import dev.legendgear.network.ModNetwork;
import dev.legendgear.registry.ModAttachments;
import dev.legendgear.registry.ModAttributes;
import dev.legendgear.registry.ModBlockEntities;
import dev.legendgear.registry.ModBlocks;
import dev.legendgear.registry.ModComponents;
import dev.legendgear.registry.ModDataMaps;
import dev.legendgear.registry.ModEffects;
import dev.legendgear.registry.ModEntities;
import dev.legendgear.registry.ModFeatures;
import dev.legendgear.registry.ModItems;
import dev.legendgear.registry.ModRecipes;
import dev.legendgear.registry.ModSounds;
import dev.legendgear.registry.ModStructures;
import dev.legendgear.registry.QuiverEnabled;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ProjectileItem;
import net.minecraft.world.level.block.DispenserBlock;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(LegendGear.MOD_ID)
public final class LegendGear {
    public static final String MOD_ID = "legendgear";

    public LegendGear(IEventBus modBus, ModContainer container) {
        List.<DeferredRegister<?>>of(ModComponents.COMPONENTS, ModAttributes.ATTRIBUTES, ModEffects.EFFECTS,
                ModSounds.SOUNDS, ModBlocks.BLOCKS, ModItems.ITEMS, ModItems.TABS, ModBlockEntities.BLOCK_ENTITIES,
                ModEntities.ENTITY_TYPES, ModAttachments.ATTACHMENTS, ModRecipes.SERIALIZERS, ModFeatures.FEATURES,
                ModStructures.TYPES, ModStructures.PIECES, QuiverEnabled.CONDITIONS, QuiverEnabled.LOOT_CONDITIONS
        ).forEach(register -> register.register(modBus));
        modBus.addListener(ModAttributes::addToPlayers);
        modBus.addListener(ModDataMaps::register);
        modBus.addListener(ModNetwork::register);
        modBus.addListener(FMLCommonSetupEvent.class, event -> event.enqueueWork(LegendGear::registerDispensing));
        if (ModList.get().isLoaded("terrablender")) {
            modBus.addListener(FMLCommonSetupEvent.class, event -> event.enqueueWork(TerraBlenderCompat::register));
        }
        container.registerConfig(ModConfig.Type.STARTUP, Config.STARTUP_SPEC);
        container.registerConfig(ModConfig.Type.SERVER, Config.SPEC);
    }

    /** Bombs and filled orbs can be fired from dispensers. */
    private static void registerDispensing() {
        ModItems.ITEMS.getEntries().stream().filter(item -> item.get() instanceof ProjectileItem)
                .forEach(item -> DispenserBlock.registerProjectileBehavior(item.get()));
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
