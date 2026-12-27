package dev.legendgear.registry;

import dev.legendgear.LegendGear;
import dev.legendgear.block.BombFlowerBlock;
import dev.legendgear.block.CaltropsBlock;
import dev.legendgear.block.ChainedBlock;
import dev.legendgear.block.ClayJarBlock;
import dev.legendgear.block.InfusedStarstoneBlock;
import dev.legendgear.block.MysticShrubBlock;
import dev.legendgear.block.SkybeamBlock;
import dev.legendgear.block.StarAltarBlock;
import dev.legendgear.block.StarbeamTorchBlock;
import dev.legendgear.block.SugarCubeBlock;
import dev.legendgear.block.SwordPedestalBlock;
import java.util.function.Supplier;
import net.minecraft.util.ColorRGBA;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ColoredFallingBlock;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.state.properties.NoteBlockInstrument;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.neoforge.common.util.DeferredSoundType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(LegendGear.MOD_ID);
    private static final SoundType CALTROPS_SOUND = new DeferredSoundType(0.5F, 1.2F, ModSounds.CALTROPS_LAND,
            ModSounds.CALTROPS_TAP, ModSounds.CALTROPS_TAP, ModSounds.CALTROPS_TAP, ModSounds.CALTROPS_TAP);

    public static final DeferredBlock<Block> STARSTONE = BLOCKS.registerSimpleBlock("starstone", starstone());
    public static final DeferredBlock<InfusedStarstoneBlock> INFUSED_STARSTONE =
            BLOCKS.registerBlock("infused_starstone", InfusedStarstoneBlock::new, starstone());
    public static final DeferredBlock<ColoredFallingBlock> STARRY_SAND = BLOCKS.register("starry_sand",
            () -> new ColoredFallingBlock(new ColorRGBA(0xDBD3A0), Properties.ofFullCopy(Blocks.SAND)));

    public static final DeferredBlock<MysticShrubBlock> MYSTIC_SHRUB = BLOCKS.registerBlock("mystic_shrub",
            MysticShrubBlock::new, plant(MapColor.COLOR_CYAN).lightLevel(state ->
                    switch (state.getValue(MysticShrubBlock.STAGE)) {
                        case NORMAL -> 5;
                        case CHARGED -> 8;
                        case CUT -> 2;
                    }));
    public static final DeferredBlock<BombFlowerBlock> BOMB_FLOWER =
            BLOCKS.registerBlock("bomb_flower", BombFlowerBlock::new, plant(MapColor.COLOR_BLUE));
    public static final DeferredBlock<DropExperienceBlock> AZURITE_ORE = BLOCKS.register("azurite_ore",
            () -> new DropExperienceBlock(UniformInt.of(2, 5), Properties.ofFullCopy(Blocks.LAPIS_ORE)));

    public static final DeferredBlock<CaltropsBlock> CALTROPS = BLOCKS.registerBlock("caltrops", CaltropsBlock::new,
            Properties.of().mapColor(MapColor.METAL).noCollission().instabreak().sound(CALTROPS_SOUND)
                    .pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<SugarCubeBlock> SUGAR_CUBE = BLOCKS.registerBlock("sugar_cube",
            SugarCubeBlock::new, Properties.of().mapColor(MapColor.SNOW).strength(0.25F).sound(SoundType.GRAVEL));
    public static final DeferredBlock<ClayJarBlock> CLAY_JAR = BLOCKS.registerBlock("clay_jar", ClayJarBlock::new,
            Properties.of().mapColor(MapColor.TERRACOTTA_RED).instabreak().sound(SoundType.DECORATED_POT_CRACKED)
                    .noOcclusion().pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<SwordPedestalBlock> SWORD_PEDESTAL = BLOCKS.registerBlock("sword_pedestal",
            SwordPedestalBlock::new, Properties.of().mapColor(MapColor.STONE).strength(4).requiresCorrectToolForDrops()
                    .noOcclusion());
    public static final DeferredBlock<SkybeamBlock> SKYBEAM = BLOCKS.registerBlock("skybeam", SkybeamBlock::new,
            obsidian().lightLevel(state -> state.getValue(SkybeamBlock.POWERED) ? 15 : 0));
    public static final DeferredBlock<StarbeamTorchBlock> STARBEAM_TORCH =
            BLOCKS.registerBlock("starbeam_torch", StarbeamTorchBlock::new, torch());
    public static final DeferredBlock<StarbeamTorchBlock.Wall> WALL_STARBEAM_TORCH = BLOCKS.register(
            "wall_starbeam_torch", () -> new StarbeamTorchBlock.Wall(torch().dropsLike(STARBEAM_TORCH.get())));

    public static final DeferredBlock<ChainedBlock> CHAINED_BLOCK = lock("chained_block", null);
    public static final DeferredBlock<ChainedBlock> IRON_LOCK = lock("iron_lock", () -> ModItems.IRON_KEY.get());
    public static final DeferredBlock<ChainedBlock> GOLD_LOCK = lock("gold_lock", () -> ModItems.GOLD_KEY.get());
    public static final DeferredBlock<ChainedBlock> DIAMOND_LOCK =
            lock("diamond_lock", () -> ModItems.DIAMOND_KEY.get());

    public static final DeferredBlock<Block> FRAGSTONE = BLOCKS.registerSimpleBlock("fragstone",
            Properties.of().mapColor(MapColor.SAND).instrument(NoteBlockInstrument.BASEDRUM).strength(3, 15)
                    .requiresCorrectToolForDrops());
    public static final DeferredBlock<Block> FILIGREED_OBSIDIAN =
            BLOCKS.registerSimpleBlock("filigreed_obsidian", obsidian());
    public static final DeferredBlock<StarAltarBlock> STAR_ALTAR =
            BLOCKS.registerBlock("star_altar", StarAltarBlock::new, obsidian().noOcclusion());

    private static Properties starstone() {
        return Properties.of()
                .mapColor(MapColor.GOLD)
                .strength(5.0F)
                .sound(SoundType.METAL)
                .lightLevel(state -> 15)
                .requiresCorrectToolForDrops();
    }

    private static Properties plant(MapColor color) {
        return Properties.of().mapColor(color).noCollission().randomTicks().instabreak().sound(SoundType.GRASS)
                .pushReaction(PushReaction.DESTROY);
    }

    private static Properties obsidian() {
        return Properties.of().mapColor(MapColor.COLOR_BLACK).instrument(NoteBlockInstrument.BASEDRUM)
                .requiresCorrectToolForDrops().strength(50, 1200);
    }

    private static Properties torch() {
        return Properties.of().noCollission().instabreak().lightLevel(state -> 15).sound(SoundType.WOOD)
                .pushReaction(PushReaction.DESTROY);
    }

    private static DeferredBlock<ChainedBlock> lock(String name, Supplier<? extends Item> key) {
        return BLOCKS.register(name, () -> new ChainedBlock(key, Properties.of().mapColor(MapColor.WOOD)
                .strength(-1, 3_600_000).sound(SoundType.WOOD).noLootTable().pushReaction(PushReaction.BLOCK)
                .isValidSpawn(Blocks::never)));
    }

    private ModBlocks() {}
}
