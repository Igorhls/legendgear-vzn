package dev.legendgear.registry;

import dev.legendgear.LegendGear;
import dev.legendgear.item.AmuletItem;
import dev.legendgear.item.BadBowItem;
import dev.legendgear.item.BombBagItem;
import dev.legendgear.item.BombItem;
import dev.legendgear.item.BoomerangItem;
import dev.legendgear.item.CaltropsItem;
import dev.legendgear.item.CatalystItem;
import dev.legendgear.item.CureFoodItem;
import dev.legendgear.item.Element;
import dev.legendgear.item.EmeraldFragmentItem;
import dev.legendgear.item.HookshotItem;
import dev.legendgear.item.IcarusWingsItem;
import dev.legendgear.item.MagicMirrorItem;
import dev.legendgear.item.MagicPowderItem;
import dev.legendgear.item.MedallionItem;
import dev.legendgear.item.MysticSeedItem;
import dev.legendgear.item.OrbItem;
import dev.legendgear.item.QuiverItem;
import dev.legendgear.item.ReedPipesItem;
import dev.legendgear.item.SlimeSwordItem;
import dev.legendgear.item.StaffItem;
import dev.legendgear.item.StarPieceItem;
import dev.legendgear.item.StardustItem;
import dev.legendgear.item.StarglassSwordItem;
import dev.legendgear.item.TitanBandItem;
import dev.legendgear.item.VesselItem;
import dev.legendgear.player.Vessels;
import dev.legendgear.spell.SpellType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.StandingAndWallBlockItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;

public final class ModItems {
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(LegendGear.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, LegendGear.MOD_ID);

    private static final Tier STARGLASS_TIER = new SimpleTier(BlockTags.INCORRECT_FOR_IRON_TOOL, 13, 16, 2, 0,
            () -> Ingredient.of(ModItems.STARGLASS.get()));
    private static final Tier SLIME_TIER = new SimpleTier(BlockTags.INCORRECT_FOR_WOODEN_TOOL, 131, 2, 0, 18,
            () -> Ingredient.of(Items.SLIME_BALL));

    // Emeralds, hearts and stars
    public static final DeferredItem<EmeraldFragmentItem> EMERALD_PIECE = ITEMS.register("emerald_piece",
            () -> new EmeraldFragmentItem(() -> Items.EMERALD, ModSounds.EMERALD_LARGE, new Item.Properties()));
    public static final DeferredItem<EmeraldFragmentItem> EMERALD_SHARD = ITEMS.register("emerald_shard",
            () -> new EmeraldFragmentItem(EMERALD_PIECE, ModSounds.EMERALD_MEDIUM, new Item.Properties()));
    public static final DeferredItem<Item> RECOVERY_HEART = ITEMS.registerSimpleItem("recovery_heart");
    public static final DeferredItem<StardustItem> STARDUST =
            ITEMS.register("stardust", () -> new StardustItem(plain()));
    public static final DeferredItem<StarPieceItem> STAR_PIECE =
            ITEMS.register("star_piece", () -> new StarPieceItem(plain()));
    public static final DeferredItem<BlockItem> STARSTONE =
            ITEMS.registerSimpleBlockItem(ModBlocks.STARSTONE, plain());
    public static final DeferredItem<Item> INFUSED_STARDUST = ITEMS.registerSimpleItem("infused_stardust", infused());
    public static final DeferredItem<Item> INFUSED_STAR_PIECE =
            ITEMS.registerSimpleItem("infused_star_piece", infused());
    public static final DeferredItem<BlockItem> INFUSED_STARSTONE =
            ITEMS.registerSimpleBlockItem(ModBlocks.INFUSED_STARSTONE, infused());
    public static final DeferredItem<BlockItem> STARRY_SAND = ITEMS.registerSimpleBlockItem(ModBlocks.STARRY_SAND);

    // Prizes of the sanctum guardian
    public static final DeferredItem<Item> SANCTUM_LIGHT =
            ITEMS.registerSimpleItem("sanctum_light", new Item.Properties().rarity(Rarity.RARE).stacksTo(16));
    public static final DeferredItem<VesselItem> HEART_CONTAINER = ITEMS.register("heart_container",
            () -> new VesselItem(Vessels.Kind.HEART, new Item.Properties().rarity(Rarity.RARE).stacksTo(16)));
    public static final DeferredItem<VesselItem> STAMINA_VESSEL = ITEMS.register("stamina_vessel",
            () -> new VesselItem(Vessels.Kind.STAMINA, new Item.Properties().rarity(Rarity.RARE).stacksTo(16)));

    // Bombs, arrows and gadgets
    public static final DeferredItem<BombItem> BOMB =
            ITEMS.registerItem("bomb", BombItem::new, new Item.Properties().stacksTo(16));
    public static final DeferredItem<BombBagItem> BOMB_BAG = ITEMS.registerItem("bomb_bag", BombBagItem::new);
    public static final DeferredItem<QuiverItem> QUIVER = ITEMS.registerItem("quiver", QuiverItem::new);
    public static final DeferredItem<BoomerangItem> MAGIC_BOOMERANG = ITEMS.register("magic_boomerang",
            () -> new BoomerangItem(() -> Items.GOLD_INGOT, plain().durability(750)));
    public static final DeferredItem<BoomerangItem> STARSTEEL_BOOMERANG = ITEMS.register("starsteel_boomerang",
            () -> new BoomerangItem(ModItems.STARSTEEL_INGOT, plain().durability(512)));
    public static final DeferredItem<HookshotItem> HOOKSHOT =
            ITEMS.registerItem("hookshot", HookshotItem::new, new Item.Properties().durability(256));
    public static final DeferredItem<CaltropsItem> CALTROPS =
            ITEMS.register("caltrops", () -> new CaltropsItem(ModBlocks.CALTROPS.get(), new Item.Properties()));

    // Utilities
    public static final DeferredItem<MagicMirrorItem> MAGIC_MIRROR =
            ITEMS.registerItem("magic_mirror", MagicMirrorItem::new, plain().stacksTo(1));
    public static final DeferredItem<Item> PHOENIX_FEATHER =
            ITEMS.registerSimpleItem("phoenix_feather", plain().stacksTo(1).fireResistant());
    public static final DeferredItem<MagicPowderItem> MAGIC_POWDER =
            ITEMS.registerItem("magic_powder", MagicPowderItem::new, infusedLook().stacksTo(16));
    public static final DeferredItem<ReedPipesItem> REED_PIPES =
            ITEMS.registerItem("reed_pipes", ReedPipesItem::new, new Item.Properties().stacksTo(1));
    public static final DeferredItem<SlimeSwordItem> SLIME_SWORD = ITEMS.register("slime_sword",
            () -> new SlimeSwordItem(SLIME_TIER,
                    new Item.Properties().attributes(SwordItem.createAttributes(SLIME_TIER, 0, -2.4F))));
    public static final DeferredItem<IcarusWingsItem> ICARUS_WINGS =
            ITEMS.registerItem("icarus_wings", IcarusWingsItem::new, plain().durability(128));

    // Food
    public static final DeferredItem<CureFoodItem> MILK_CHOCOLATE = ITEMS.registerItem("milk_chocolate",
            CureFoodItem::new, new Item.Properties().stacksTo(16).food(new FoodProperties.Builder().nutrition(2)
                    .saturationModifier(0.6F).alwaysEdible().build()));
    public static final DeferredItem<Item> REDSTONE_ROCK_CANDY = candy("redstone_rock_candy", MobEffects.DAMAGE_BOOST);
    public static final DeferredItem<Item> LAPIS_ROCK_CANDY = candy("lapis_rock_candy", MobEffects.JUMP);
    public static final DeferredItem<Item> EMERALD_ROCK_CANDY = candy("emerald_rock_candy", MobEffects.DIG_SPEED);
    public static final DeferredItem<Item> DIAMOND_ROCK_CANDY =
            candy("diamond_rock_candy", MobEffects.DAMAGE_RESISTANCE);
    public static final DeferredItem<BlockItem> SUGAR_CUBE = ITEMS.registerSimpleBlockItem(ModBlocks.SUGAR_CUBE);

    // Medallions, amulets and accessories
    public static final DeferredItem<MedallionItem> EARTH_MEDALLION = medallion(Element.EARTH);
    public static final DeferredItem<MedallionItem> WIND_MEDALLION = medallion(Element.WIND);
    public static final DeferredItem<MedallionItem> FIRE_MEDALLION = medallion(Element.FIRE);
    public static final DeferredItem<AmuletItem> GEO_AMULET = amulet("geo_amulet", Element.EARTH);
    public static final DeferredItem<AmuletItem> AERO_AMULET = amulet("aero_amulet", Element.WIND);
    public static final DeferredItem<AmuletItem> PYRO_AMULET = amulet("pyro_amulet", Element.FIRE);
    public static final DeferredItem<TitanBandItem> TITAN_BAND =
            ITEMS.registerItem("titan_band", TitanBandItem::new, plain().durability(50));

    // Plants, building and dungeon blocks
    public static final DeferredItem<BlockItem> MYSTIC_SHRUB = ITEMS.registerSimpleBlockItem(ModBlocks.MYSTIC_SHRUB);
    public static final DeferredItem<MysticSeedItem> MYSTIC_SEED =
            ITEMS.registerItem("mystic_seed", MysticSeedItem::new, plain());
    public static final DeferredItem<BlockItem> BOMB_FLOWER = ITEMS.registerSimpleBlockItem(ModBlocks.BOMB_FLOWER);
    public static final DeferredItem<BlockItem> CLAY_JAR = ITEMS.registerSimpleBlockItem(ModBlocks.CLAY_JAR);
    public static final DeferredItem<BlockItem> SWORD_PEDESTAL =
            ITEMS.registerSimpleBlockItem(ModBlocks.SWORD_PEDESTAL);
    public static final DeferredItem<BlockItem> SKYBEAM = ITEMS.registerSimpleBlockItem(ModBlocks.SKYBEAM);
    public static final DeferredItem<StandingAndWallBlockItem> STARBEAM_TORCH = ITEMS.register("starbeam_torch",
            () -> new StandingAndWallBlockItem(ModBlocks.STARBEAM_TORCH.get(), ModBlocks.WALL_STARBEAM_TORCH.get(),
                    new Item.Properties(), Direction.DOWN));
    public static final DeferredItem<BlockItem> CHAINED_BLOCK = ITEMS.registerSimpleBlockItem(ModBlocks.CHAINED_BLOCK);
    public static final DeferredItem<BlockItem> IRON_LOCK = ITEMS.registerSimpleBlockItem(ModBlocks.IRON_LOCK);
    public static final DeferredItem<BlockItem> GOLD_LOCK = ITEMS.registerSimpleBlockItem(ModBlocks.GOLD_LOCK);
    public static final DeferredItem<BlockItem> DIAMOND_LOCK = ITEMS.registerSimpleBlockItem(ModBlocks.DIAMOND_LOCK);
    public static final DeferredItem<Item> IRON_KEY = ITEMS.registerSimpleItem("iron_key");
    public static final DeferredItem<Item> GOLD_KEY = ITEMS.registerSimpleItem("gold_key");
    public static final DeferredItem<Item> DIAMOND_KEY = ITEMS.registerSimpleItem("diamond_key");
    public static final DeferredItem<BlockItem> FRAGSTONE = ITEMS.registerSimpleBlockItem(ModBlocks.FRAGSTONE);
    public static final DeferredItem<BlockItem> FILIGREED_OBSIDIAN =
            ITEMS.registerSimpleBlockItem(ModBlocks.FILIGREED_OBSIDIAN);
    public static final DeferredItem<BlockItem> STAR_ALTAR = ITEMS.registerSimpleBlockItem(ModBlocks.STAR_ALTAR);
    public static final DeferredItem<BlockItem> AZURITE_ORE = ITEMS.registerSimpleBlockItem(ModBlocks.AZURITE_ORE);

    // Starcraft materials
    public static final DeferredItem<Item> AZURITE_DUST = ITEMS.registerSimpleItem("azurite_dust");
    public static final DeferredItem<Item> STARGLASS = ITEMS.registerSimpleItem("starglass", plain());
    public static final DeferredItem<Item> STARSTEEL_DUST = ITEMS.registerSimpleItem("starsteel_dust", plain());
    public static final DeferredItem<Item> STARSTEEL_INGOT = ITEMS.registerSimpleItem("starsteel_ingot", plain());
    public static final DeferredItem<CatalystItem> DIMENSIONAL_CATALYST =
            ITEMS.registerItem("dimensional_catalyst", CatalystItem::new, plain());
    public static final DeferredItem<StarglassSwordItem> STARGLASS_SWORD =
            ITEMS.register("starglass_sword", () -> new StarglassSwordItem(STARGLASS_TIER, plain()));
    public static final DeferredItem<BadBowItem> BAD_BOW =
            ITEMS.registerItem("bad_bow", BadBowItem::new, new Item.Properties().durability(64));

    // Orbs
    public static final DeferredItem<Item> EMPTY_ORB =
            ITEMS.registerSimpleItem("empty_orb", new Item.Properties().stacksTo(16));
    public static final DeferredItem<OrbItem> WATER_ORB = orb("water_orb", OrbItem.flood(false, 1.5));
    public static final DeferredItem<OrbItem> LAVA_ORB = orb("lava_orb", OrbItem.flood(true, 1));
    public static final DeferredItem<OrbItem> MILK_ORB = orb("milk_orb", OrbItem.cure(3));
    public static final DeferredItem<OrbItem> BLAST_ORB = orb("blast_orb", OrbItem.spell(SpellType.BLAST, 1.5, 6));
    public static final DeferredItem<OrbItem> TWINKLE_ORB = orb("twinkle_orb", OrbItem.spell(SpellType.TWINKLE, 6, 8));
    public static final DeferredItem<OrbItem> FIRE_ORB = orb("fire_orb", OrbItem.spell(SpellType.FIRE, 6, 10));
    public static final DeferredItem<OrbItem> ZAP_ORB = orb("zap_orb", OrbItem.spell(SpellType.ZAP, 6, 10));
    public static final DeferredItem<OrbItem> ICE_ORB = orb("ice_orb", OrbItem.spell(SpellType.ICE, 6, 10));

    // Staves
    public static final DeferredItem<StaffItem> TWINKLE_STAFF = staff("twinkle_staff", 64,
            new StaffItem.Stats(SpellType.TWINKLE, 3, 3, 2.75, 7, 1.25F, false));
    public static final DeferredItem<StaffItem> FIRE_STAFF = staff("fire_staff", 128,
            new StaffItem.Stats(SpellType.FIRE, 4, 4, 3.5, 6, 1.5F, false));
    public static final DeferredItem<StaffItem> ICE_STAFF = staff("ice_staff", 128,
            new StaffItem.Stats(SpellType.ICE, 4, 4, 3, 6, 1.5F, true));
    public static final DeferredItem<StaffItem> ZAP_STAFF = staff("zap_staff", 128,
            new StaffItem.Stats(SpellType.ZAP, 4, 4, 2.25, 9, 1.5F, true));

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("legendgear",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.legendgear"))
                    .icon(() -> STAR_PIECE.get().getDefaultInstance())
                    .displayItems((parameters, output) -> ITEMS.getEntries().forEach(item -> {
                        if (item == QUIVER && !dev.legendgear.Config.ENABLE_QUIVER.get()) {
                            return;
                        }
                        ItemStack stack = item.get().getDefaultInstance();
                        output.accept(stack);
                        if (item.get() instanceof dev.legendgear.item.CountedContainerItem container) {
                            ItemStack full = stack.copy();
                            dev.legendgear.item.CountedContainerItem.setCount(full, container.capacity());
                            output.accept(full);
                        }
                    }))
                    .build());

    private static Item.Properties plain() {
        return new Item.Properties().rarity(Rarity.UNCOMMON);
    }

    private static Item.Properties infusedLook() {
        return plain().component(DataComponents.ENCHANTMENT_GLINT_OVERRIDE, true);
    }

    private static Item.Properties infused() {
        return infusedLook().rarity(Rarity.EPIC);
    }

    private static DeferredItem<Item> candy(String name, Holder<MobEffect> effect) {
        int amplifier = effect == MobEffects.DAMAGE_BOOST ? 0 : effect == MobEffects.JUMP ? 1 : 3;
        return ITEMS.register(name, () -> new Item(new Item.Properties().stacksTo(16).food(new FoodProperties.Builder()
                .nutrition(2).saturationModifier(0.1F).alwaysEdible()
                .effect(() -> new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 300, 2), 1)
                .effect(() -> new MobEffectInstance(effect, 300, amplifier), 1)
                .usingConvertsTo(Items.STICK).build())));
    }

    private static DeferredItem<MedallionItem> medallion(Element element) {
        return ITEMS.register(element.getSerializedName() + "_medallion", () -> new MedallionItem(element, plain()));
    }

    private static DeferredItem<AmuletItem> amulet(String name, Element element) {
        return ITEMS.register(name, () -> new AmuletItem(element, plain().durability(50)));
    }

    private static DeferredItem<OrbItem> orb(String name, OrbItem.Content content) {
        return ITEMS.register(name, () -> new OrbItem(content, plain().stacksTo(16)));
    }

    private static DeferredItem<StaffItem> staff(String name, int uses, StaffItem.Stats stats) {
        return ITEMS.register(name, () -> new StaffItem(stats, plain().durability(uses)));
    }

    private ModItems() {}
}
