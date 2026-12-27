package dev.legendgear.player;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.util.RandomSource;

/**
 * Per-player progress towards the next falling star, plus the "banks" that stop emeralds from being farmed in
 * one spot: each drop spends from a bank, and only killing monsters in new places refills it.
 */
public final class StarStats {
    static final int STAR_COOLDOWN = 20 * 30;
    static final int STAR_COOLDOWN_FUZZ = 20 * 15;
    static final int HUNTING_CHARGE_BONUS = 300;
    static final int MAX_BANK = 6;
    static final double REFILL_DISTANCE = 16;

    public static final Codec<StarStats> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.INT.fieldOf("star_charge").forGetter(s -> s.starCharge),
            Codec.INT.fieldOf("star_cooldown").forGetter(s -> s.starCooldown),
            Codec.INT.fieldOf("stars_collected").forGetter(s -> s.starsCollected),
            Codec.INT.fieldOf("mob_emerald_bank").forGetter(s -> s.mobEmeraldBank),
            Codec.INT.fieldOf("grass_emerald_bank").forGetter(s -> s.grassEmeraldBank),
            Codec.INT.fieldOf("last_kill_x").forGetter(s -> s.lastKillX),
            Codec.INT.fieldOf("last_kill_z").forGetter(s -> s.lastKillZ)
    ).apply(instance, StarStats::new));

    private int starCharge;
    private int starCooldown;
    private int starsCollected;
    private int mobEmeraldBank = MAX_BANK;
    private int grassEmeraldBank = MAX_BANK;
    private int lastKillX;
    private int lastKillZ;

    public StarStats() {}

    private StarStats(int starCharge, int starCooldown, int starsCollected, int mobEmeraldBank, int grassEmeraldBank,
            int lastKillX, int lastKillZ) {
        this.starCharge = starCharge;
        this.starCooldown = starCooldown;
        this.starsCollected = starsCollected;
        this.mobEmeraldBank = mobEmeraldBank;
        this.grassEmeraldBank = grassEmeraldBank;
        this.lastKillX = lastKillX;
        this.lastKillZ = lastKillZ;
    }

    /** Advances one tick under the night sky, gaining that much charge. Returns true when a star should fall now. */
    public boolean tickUnderNightSky(int chargeCost, int chargeRate, RandomSource random) {
        starCharge += chargeRate;
        // The archived 1.7.10 source only advances this counter while it is 0, so its stars never fall.
        // This follows the earlier revision, where it always advances.
        if (starCharge < chargeCost || ++starCooldown < STAR_COOLDOWN) {
            return false;
        }
        starCharge -= chargeCost;
        starCooldown = -random.nextInt(STAR_COOLDOWN_FUZZ);
        return true;
    }

    /** Records a kill at the given position, refilling the banks if the player has moved since the last refill. */
    public void recordKill(int x, int z) {
        int bonus = (int) (Math.hypot((double) lastKillX - x, (double) lastKillZ - z) / REFILL_DISTANCE);
        if (bonus <= 0) {
            return;
        }
        lastKillX = x;
        lastKillZ = z;
        starCharge += HUNTING_CHARGE_BONUS;
        mobEmeraldBank = Math.min(MAX_BANK, mobEmeraldBank + bonus);
        grassEmeraldBank = Math.min(MAX_BANK, grassEmeraldBank + bonus);
    }

    public boolean spendMobEmerald() {
        if (mobEmeraldBank <= 0) {
            return false;
        }
        mobEmeraldBank--;
        return true;
    }

    public boolean hasGrassEmeralds() {
        return grassEmeraldBank > 0;
    }

    public void spendGrassEmerald() {
        grassEmeraldBank--;
    }

    public void addStarCollected() {
        starsCollected++;
    }

    public int starsCollected() {
        return starsCollected;
    }
}
