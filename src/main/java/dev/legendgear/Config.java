package dev.legendgear;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Per-world settings. Defaults match the original values. */
public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue ENABLE_EMERALD_DROPS = BUILDER
            .comment("Whether monsters and grass drop emerald shards.")
            .define("enableEmeraldDrops", true);
    public static final ModConfigSpec.BooleanValue ENABLE_HEART_DROPS = BUILDER
            .comment("Whether monsters drop recovery hearts.")
            .define("enableHeartDrops", true);
    public static final ModConfigSpec.DoubleValue HEART_DROP_RATE = BUILDER
            .comment("Multiplies how many recovery hearts monsters drop. 0.5 is half as many, 2 is twice as many.")
            .defineInRange("heartDropRate", 1.0, 0.0, 20.0);
    public static final ModConfigSpec.DoubleValue EMERALD_DROP_RATE = BUILDER
            .comment("Multiplies how many emerald shards monsters drop and how often grass does.")
            .defineInRange("emeraldDropRate", 1.0, 0.0, 20.0);
    public static final ModConfigSpec.BooleanValue ENABLE_FALLING_STARS = BUILDER
            .comment("Whether stars fall naturally near players at night.")
            .define("enableFallingStars", true);
    public static final ModConfigSpec.IntValue STAR_CHARGE_COST = BUILDER
            .comment("Ticks a player must spend under the night sky to attract a star. Hunting speeds this up.")
            .defineInRange("starChargeCost", 10_000, 1, Integer.MAX_VALUE);
    public static final ModConfigSpec.IntValue STAR_FIELD_CHARGE_RATE = BUILDER
            .comment("How many times faster stars are attracted in star fields.")
            .defineInRange("starFieldChargeRate", 3, 1, 1000);
    public static final ModConfigSpec.IntValue STAR_FADE_TICKS = BUILDER
            .comment("Ticks before a landed star fades into stardust.")
            .defineInRange("starFadeTicks", 20 * 22, 20, 20 * 60 * 60);
    public static final ModConfigSpec.DoubleValue STAR_IMPACT_POWER = BUILDER
            .comment("Explosion power of a star landing. It hurts entities but never breaks blocks. 0 disables it.")
            .defineInRange("starImpactPower", 5.0, 0.0, 20.0);
    public static final ModConfigSpec.IntValue INFUSE_LEVELS = BUILDER
            .comment("Experience levels spent to infuse a star piece.")
            .defineInRange("infuseLevels", 3, 0, 100);

    public static final ModConfigSpec.IntValue BOMB_DAMAGE = BUILDER
            .comment("Damage dealt by a bomb.")
            .defineInRange("bombDamage", 5, 0, 1000);
    public static final ModConfigSpec.BooleanValue BOMBS_BREAK_BLOCKS = BUILDER
            .comment("Whether bombs break the blocks in the legendgear:bombable tag.")
            .define("bombsBreakBlocks", true);
    public static final ModConfigSpec.IntValue BOMB_BAG_CAPACITY = BUILDER
            .comment("How many bombs a bomb bag holds.")
            .defineInRange("bombBagCapacity", 50, 1, 999);
    public static final ModConfigSpec.IntValue QUIVER_CAPACITY = BUILDER
            .comment("How many arrows a quiver holds, of all kinds together.")
            .defineInRange("quiverCapacity", 200, 1, 999);
    public static final ModConfigSpec.IntValue MAX_HEART_CONTAINERS = BUILDER
            .comment("How many heart containers each player can use. Each adds one heart.")
            .defineInRange("maxHeartContainers", 10, 0, 100);
    public static final ModConfigSpec.IntValue MAX_STAMINA_VESSELS = BUILDER
            .comment("How many stamina vessels each player can use. Each adds a fifth of a wheel.")
            .defineInRange("maxStaminaVessels", 10, 0, 45);
    public static final ModConfigSpec.DoubleValue GLIDE_STAMINA_COST = BUILDER
            .comment("Stamina used per tick of gliding on Icarus wings. A wheel is 100, so 0.5 lasts for 10 seconds.")
            .defineInRange("glideStaminaCost", 0.5, 0.0, 100.0);
    public static final ModConfigSpec.BooleanValue SPRINTING_USES_STAMINA = BUILDER
            .comment("Whether sprinting uses up stamina, for a more demanding game.")
            .define("sprintingUsesStamina", false);
    public static final ModConfigSpec.IntValue BOOMERANG_DAMAGE = BUILDER
            .comment("Damage dealt by a thrown boomerang.")
            .defineInRange("boomerangDamage", 6, 0, 1000);
    public static final ModConfigSpec.DoubleValue SHRUB_JACKPOT_CHANCE = BUILDER
            .comment("Chance of a special prize when hitting an energized mystic shrub during a thunderstorm.")
            .defineInRange("shrubJackpotChance", 0.05, 0.0, 1.0);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private static final ModConfigSpec.Builder CLIENT_BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue PRISMATIC_XP = CLIENT_BUILDER
            .comment("Draw experience orbs as rainbow-colored gems.")
            .define("prismaticXp", true);

    public static final ModConfigSpec CLIENT_SPEC = CLIENT_BUILDER.build();

    private static final ModConfigSpec.Builder STARTUP_BUILDER = new ModConfigSpec.Builder();

    /** Recipes load before the per-world config does, so this one cannot be a part of it. */
    public static final ModConfigSpec.BooleanValue ENABLE_QUIVER = STARTUP_BUILDER
            .comment("Whether quivers can be crafted and found. Turn this off if another mod already adds a quiver.",
                    "Quivers that already exist keep working. Needs a restart.")
            .gameRestart().define("enableQuiver", true);

    public static final ModConfigSpec STARTUP_SPEC = STARTUP_BUILDER.build();

    /** For code that also runs on the title screen, before the per-world config exists. */
    public static int getOrDefault(ModConfigSpec.IntValue value) {
        return SPEC.isLoaded() ? value.get() : value.getDefault();
    }

    private Config() {}
}
