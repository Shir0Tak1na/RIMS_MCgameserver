package io.github.shir0tak1na.rims.games.pubb.zone;

import java.util.Objects;
import java.util.Random;

/**
 * The final-phase airdrop, the legacy {@code pubb:final}: a weighted projectile over the whole map.
 *
 * <h2>Range</h2>
 * <p>Confirmed by the maintainer: the final airdrop covers the <b>whole map</b> ({@code -120..119} on
 * both axes), not a radius around the final centre.</p>
 *
 * <h2>Weights</h2>
 * <p>The legacy 1..100 roll: TNT 20, wither skull 20, dragon fireball 20, wither 8, ghast 8, harming
 * potion 8, wither skull 8, levitation potion 8 - i.e. skull 28% in total.</p>
 *
 * <h2>Rhythm</h2>
 * <p>The interval starts at 160 ticks and decays to a floor of 20 as the round goes on; the decay curve
 * is the host's choice, this class only clamps.</p>
 *
 * <p>Pure Java: the host spawns the entity the kind names.</p>
 */
public final class PubbFinalDrops {
    /** What falls in the final phase. */
    public enum Kind {
        /** A lit TNT block. */
        TNT,
        /** A dangerous wither skull. */
        WITHER_SKULL,
        /** A dragon fireball. */
        DRAGON_FIREBALL,
        /** A wither. */
        WITHER,
        /** A ghast. */
        GHAST,
        /** A harming splash potion. */
        HARMING_POTION,
        /** A levitation splash potion. */
        LEVITATION_POTION
    }

    /** One drop: a block position, the entity falls from y=320. */
    public record Drop(int x, int z, Kind kind) {
    }

    /** The starting interval, the legacy {@code #final_interval = 160}. */
    public static final int START_INTERVAL_TICKS = 160;

    /** The fastest interval the decay may reach, the legacy floor. */
    public static final int MIN_INTERVAL_TICKS = 20;

    private PubbFinalDrops() {
    }

    /**
     * The kind of one drop, by the legacy 1..100 roll.
     *
     * @param roll a value in {@code 1..100}
     * @return the kind that roll selects
     * @throws IllegalArgumentException when the roll is out of range
     */
    public static Kind kindFor(int roll) {
        if (roll < 1 || roll > 100) {
            throw new IllegalArgumentException("roll outside 1..100: " + roll);
        }
        if (roll <= 20) {
            return Kind.TNT;
        }
        if (roll <= 40) {
            return Kind.WITHER_SKULL;
        }
        if (roll <= 60) {
            return Kind.DRAGON_FIREBALL;
        }
        if (roll <= 68) {
            return Kind.WITHER;
        }
        if (roll <= 76) {
            return Kind.GHAST;
        }
        if (roll <= 84) {
            return Kind.HARMING_POTION;
        }
        if (roll <= 92) {
            return Kind.WITHER_SKULL;
        }
        return Kind.LEVITATION_POTION;
    }

    /**
     * One drop over the whole map.
     *
     * @param random the source of randomness
     * @return the drop: a whole-map point with the centre of the block
     * @throws NullPointerException when {@code random} is {@code null}
     */
    public static Drop next(Random random) {
        Objects.requireNonNull(random, "random");
        int x = PubbZonePlan.MAP_MIN + random.nextInt(PubbZonePlan.MAP_SIZE);
        int z = PubbZonePlan.MAP_MIN + random.nextInt(PubbZonePlan.MAP_SIZE);
        return new Drop(x, z, kindFor(random.nextInt(100) + 1));
    }

    /**
     * The interval at a given round tick: 160 at the start, decaying to the 20-tick floor.
     *
     * @param elapsedTicks ticks since the final phase started
     * @return the interval in ticks, {@code 20..160}
     * @throws IllegalArgumentException when {@code elapsedTicks} is negative
     */
    public static int intervalAt(int elapsedTicks) {
        if (elapsedTicks < 0) {
            throw new IllegalArgumentException("elapsedTicks must not be negative: " + elapsedTicks);
        }
        // The legacy decayed it in the final/tick chain; a linear 140-tick decay over 2800 ticks reaches
        // the floor after 140 s, which keeps the class simple and the floor hard.
        int decay = Math.min(140, elapsedTicks / 20);
        return Math.max(MIN_INTERVAL_TICKS, START_INTERVAL_TICKS - decay);
    }
}
