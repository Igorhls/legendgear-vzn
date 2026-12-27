package dev.legendgear.client;

import dev.legendgear.Config;
import dev.legendgear.LegendGear;
import dev.legendgear.item.CountedContainerItem;
import dev.legendgear.item.MagicMirrorItem;
import dev.legendgear.registry.ModBlockEntities;
import dev.legendgear.registry.ModEntities;
import dev.legendgear.registry.ModItems;
import net.minecraft.client.renderer.entity.NoopRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.entity.EntityType;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.event.AddPackFindersEvent;

@Mod(value = LegendGear.MOD_ID, dist = Dist.CLIENT)
public final class ClientSetup {
    public ClientSetup(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.CLIENT, Config.CLIENT_SPEC);
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        modBus.addListener(ClientSetup::registerRenderers);
        modBus.addListener(ExtraModels::register);
        modBus.addListener(AddPackFindersEvent.class, event -> event.addPackFinders(
                LegendGear.id("resourcepacks/legacy"), PackType.CLIENT_RESOURCES,
                Component.translatable("pack.legendgear.legacy"), PackSource.BUILT_IN, false, Pack.Position.TOP));
        modBus.addListener(EntityRenderersEvent.RegisterLayerDefinitions.class,
                event -> event.registerLayerDefinition(WornModels.LAYER, WornModels::createLayer));
        modBus.addListener(EntityRenderersEvent.AddLayers.class, ClientSetup::addWornLayers);
        modBus.addListener(FMLClientSetupEvent.class,
                event -> event.enqueueWork(() -> {
                    registerItemProperties();
                    if (ModList.get().isLoaded("curios")) {
                        CuriosRenderers.register();
                    }
                }));
        modBus.addListener(RegisterKeyMappingsEvent.class, event -> {
            event.register(ClientEvents.WHEEL);
            event.register(ClientEvents.QUICK_ITEM);
        });
        modBus.addListener(RegisterItemDecorationsEvent.class, event ->
                ModItems.ITEMS.getEntries().stream().filter(item -> item.get() instanceof CountedContainerItem)
                        .forEach(item -> event.register(item.get(), ClientEvents::drawStoredCount)));
        modBus.addListener(RegisterGuiLayersEvent.class, event -> {
            event.registerAbove(VanillaGuiLayers.CROSSHAIR, LegendGear.id("cast_bar"), ClientEvents::drawCastBar);
            event.registerAbove(VanillaGuiLayers.CROSSHAIR, LegendGear.id("stamina"), StaminaHud::draw);
            event.registerAbove(VanillaGuiLayers.HOTBAR, LegendGear.id("next_arrow"), ClientEvents::drawNextArrow);
        });
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.FALLING_STAR.get(), FallingStarRenderer::new);
        event.registerEntityRenderer(ModEntities.BOMB.get(), BombRenderer::new);
        event.registerEntityRenderer(ModEntities.BOOMERANG.get(), BoomerangRenderer::new);
        event.registerEntityRenderer(ModEntities.HOOKSHOT_HOOK.get(), HookRenderer::new);
        event.registerEntityRenderer(ModEntities.CALTROPS.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.MEDALLION.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.ORB.get(), ThrownItemRenderer::new);
        event.registerEntityRenderer(ModEntities.GRIND_STAR.get(), GrindStarRenderer::new);
        event.registerEntityRenderer(ModEntities.ELEMENTAL_EFFECT.get(), NoopRenderer::new);
        event.registerEntityRenderer(ModEntities.SPELL_BURST.get(), SpellBurstRenderer::new);
        event.registerEntityRenderer(EntityType.EXPERIENCE_ORB, PrismaticOrbRenderer::new);
        event.registerBlockEntityRenderer(ModBlockEntities.HELD_ITEM.get(),
                context -> new BlockEffectRenderers.Pedestal());
        event.registerBlockEntityRenderer(ModBlockEntities.SKYBEAM.get(),
                context -> new BlockEffectRenderers.Skybeam());
        event.registerBlockEntityRenderer(ModBlockEntities.SHIMMER.get(),
                context -> new BlockEffectRenderers.Shimmer());
    }

    /** Wings also show when worn as a chestplate. */
    private static void addWornLayers(EntityRenderersEvent.AddLayers event) {
        WornModels.bake(event.getEntityModels());
        for (var skin : event.getSkins()) {
            if (event.getSkin(skin) instanceof PlayerRenderer renderer) {
                renderer.addLayer(new WornModels.ChestWings(renderer));
            }
        }
    }

    /** Switches between the textures of an item while it is in use. */
    private static void registerItemProperties() {
        ResourceLocation using = LegendGear.id("using");
        ItemProperties.register(ModItems.HOOKSHOT.get(), using, (stack, level, entity, seed) ->
                entity != null && entity.getUseItem() == stack && entity.getTicksUsingItem() > 3 ? 1 : 0);
        ItemProperties.register(ModItems.BAD_BOW.get(), using, (stack, level, entity, seed) ->
                entity == null || entity.getUseItem() != stack ? 0 : entity.getTicksUsingItem() < 6 ? 0.5F : 1);
        ItemProperties.register(ModItems.MAGIC_MIRROR.get(), using, (stack, level, entity, seed) -> {
            if (entity == null) {
                return 0;
            }
            return entity.getUseItem() == stack ? 1 : MagicMirrorItem.canReturn(stack, entity.level(), entity)
                    ? 0.5F : 0;
        });
    }
}
