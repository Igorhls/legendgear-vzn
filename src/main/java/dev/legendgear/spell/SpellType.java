package dev.legendgear.spell;

/** Spells released by staves and thrown orbs. */
public enum SpellType {
    TWINKLE(10),
    BLAST(2),
    FIRE(15),
    ZAP(10),
    ICE(10);

    /** How long it keeps hitting creatures that enter, in ticks. */
    public final int duration;

    SpellType(int duration) {
        this.duration = duration;
    }
}
