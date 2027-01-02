package io.github.shir0tak1na.rims.games.pubb.zone;

import java.util.Objects;
import java.util.Random;

/**
 * The ring geometry of the legacy {@code pubb:zone} subsystem, in the same fixed point it used.
 *
 * <h2>Fixed point x1000</h2>
 * <p>The legacy stores the centre and the side length as integers scaled by 1000, so a centre at
 * {@code (x + 0.5)} is representable and the half-length never truncates. Every value here is in those
 * milli-blocks; block coordinates only appear at the edges of the API.</p>
 *
 * <h2>The even-boundary rule</h2>
 * <p>A ring centre always sits on a block centre - {@code (anchor * 2 + 1) * 500} - and every side
 * length is forced odd ({@code 240 * pct / 100}, minus one when even). Together they are the whole
 * "even boundary -1" convention: the ring covers an odd number of blocks around a block centre, never
 * half a block.</p>
 *
 * <h2>Sizes</h2>
 * <ul>
 *   <li>initial ring: {@code 481} blocks - twice the map plus one, so a ring anchored anywhere inside
 *       the map still contains the whole map;</li>
 *   <li>tiers 1..5 shrink to <b>85 / 65 / 45 / 25 / 5 %</b> of 240: 203, 155, 107, 59 and
 *       <b>11</b> blocks (the maintainer confirmed 11 as the final ring);</li>
 *   <li>tier 6 is the deathmatch: size 0 at the anchor.</li>
 * </ul>
 *
 * <p>Pure Java: no Minecraft type is imported.</p>
 */
public final class PubbZonePlan {
    /** Lowest map block, inclusive. */
    public static final int MAP_MIN = -120;

    /** Highest map block, inclusive. */
    public static final int MAP_MAX = 119;

    /** Map edge in blocks. */
    public static final int MAP_SIZE = 240;

    /** Fixed point scale of every coordinate in this class. */
    public static final int MILLI = 1000;

    /** Size of the initial ring: twice the map plus one, so it covers the map from any anchor. */
    public static final int INITIAL_SIZE_MILLI = 481 * MILLI;

    /** Highest ground tier; 6 is the deathmatch. */
    public static final int DEATHMATCH_TIER = 6;

    /** Shrink percentage of tiers 1..5. */
    private static final int[] TIER_PERCENT = {0, 85, 65, 45, 25, 5, 0};

    /** Out-of-zone base damage of tiers 1..6, the legacy {@code zone/damage/set_base}. */
    private static final int[] TIER_BASE_DAMAGE = {0, 10, 50, 75, 100, 125, 150};

    /** Shrink duration in seconds of tiers 1..5, the legacy {@code cfg_s0..s4}. */
    private static final int[] TIER_SHRINK_SECONDS = {0, 45, 45, 45, 60, 60, 60};

    /** Ticks the deathmatch ring takes, the legacy tier 6 duration. */
    private static final int DEATHMATCH_TICKS = 1200;

    /** How many random centres the legacy planner samples before falling back. */
    private static final int PLANNER_ATTEMPTS = 10;

    /**
     * One ring: a centre on a block centre and an odd side length, both in milli-blocks.
     *
     * @param centerXMilli centre x, {@code (block + 0.5) * 1000}
     * @param centerZMilli centre z
     * @param sizeMilli side length in milli-blocks, {@code 0} for the deathmatch
     */
    public record Ring(int centerXMilli, int centerZMilli, int sizeMilli) {
        public Ring {
            if (sizeMilli < 0) {
                throw new IllegalArgumentException("ring size must not be negative: " + sizeMilli);
            }
        }

        /** The left edge in milli-blocks. */
        public int minXMilli() {
            return centerXMilli - sizeMilli / 2;
        }

        /** The right edge in milli-blocks. */
        public int maxXMilli() {
            return centerXMilli + sizeMilli / 2;
        }

        /** The bottom edge in milli-blocks. */
        public int minZMilli() {
            return centerZMilli - sizeMilli / 2;
        }

        /** The top edge in milli-blocks. */
        public int maxZMilli() {
            return centerZMilli + sizeMilli / 2;
        }

        /** Side length in whole blocks. */
        public int sizeBlocks() {
            return sizeMilli / MILLI;
        }

        /** Centre block x (floor of the centre coordinate). */
        public int centerBlockX() {
            return Math.floorDiv(centerXMilli, MILLI);
        }

        /** Centre block z. */
        public int centerBlockZ() {
            return Math.floorDiv(centerZMilli, MILLI);
        }

        /**
         * How far a position is beyond the nearest edge, in blocks; zero inside the ring.
         *
         * <p>The distance term of the damage model uses this: a position one block outside the line is
         * one block beyond it, and a position at the centre is zero rather than the centre distance.</p>
         *
         * @param x the position x, in blocks (not a block index)
         * @param z the position z
         * @return the shortest distance from {@code (x, z)} to the ring, or zero when inside
         */
        public double distanceBeyond(double x, double z) {
            double dx = Math.max(0.0D, Math.max(minXMilli() / (double) MILLI - x,
                    x - maxXMilli() / (double) MILLI));
            double dz = Math.max(0.0D, Math.max(minZMilli() / (double) MILLI - z,
                    z - maxZMilli() / (double) MILLI));
            return Math.hypot(dx, dz);
        }

        /**
         * Whether a block's centre is inside the ring.
         *
         * <p>The legacy tests the player position against the milli edges, so a block whose centre is
         * exactly on an edge is inside and a block on the other side of it is not.</p>
         *
         * @param blockX block x
         * @param blockZ block z
         * @return {@code true} when {@code block + 0.5} is within the ring on both axes
         */
        public boolean containsBlock(int blockX, int blockZ) {
            long x = (long) blockX * MILLI + MILLI / 2;
            long z = (long) blockZ * MILLI + MILLI / 2;
            return x >= minXMilli() && x <= maxXMilli() && z >= minZMilli() && z <= maxZMilli();
        }

        /**
         * The ring at one tick of a shrink, interpolating the four edges linearly.
         *
         * @param target the ring the shrink ends on
         * @param tick the current tick, {@code 0..totalTicks}
         * @param totalTicks the shrink duration in ticks
         * @return the ring at that tick
         * @throws NullPointerException when {@code target} is {@code null}
         * @throws IllegalArgumentException when the tick or duration is out of range
         */
        public Ring interpolateTo(Ring target, int tick, int totalTicks) {
            Objects.requireNonNull(target, "target");
            if (totalTicks <= 0) {
                throw new IllegalArgumentException("totalTicks must be positive: " + totalTicks);
            }
            if (tick < 0 || tick > totalTicks) {
                throw new IllegalArgumentException("tick " + tick + " outside 0.." + totalTicks);
            }
            long minX = lerp(minXMilli(), target.minXMilli(), tick, totalTicks);
            long maxX = lerp(maxXMilli(), target.maxXMilli(), tick, totalTicks);
            long minZ = lerp(minZMilli(), target.minZMilli(), tick, totalTicks);
            long maxZ = lerp(maxZMilli(), target.maxZMilli(), tick, totalTicks);
            long centerX = (minX + maxX) / 2;
            long centerZ = (minZ + maxZ) / 2;
            return new Ring((int) centerX, (int) centerZ, (int) (maxX - minX));
        }

        private static long lerp(int from, int to, int tick, int totalTicks) {
            return from + (long) (to - from) * tick / totalTicks;
        }
    }

    private PubbZonePlan() {
    }

    /**
     * The initial ring: {@code 481} blocks centred on the anchor block.
     *
     * @param anchorX the anchor block x, {@code -120..119}
     * @param anchorZ the anchor block z
     * @return the opening ring
     */
    public static Ring initial(int anchorX, int anchorZ) {
        return new Ring(centerOf(anchorX), centerOf(anchorZ), INITIAL_SIZE_MILLI);
    }

    /**
     * The side length of one tier in milli-blocks.
     *
     * <p>Tier 0 is the initial ring, tiers 1..5 are the percentages with the even-boundary rule, tier 6
     * is the deathmatch (size 0).</p>
     *
     * @param tier 0..6
     * @return the size in milli-blocks
     * @throws IllegalArgumentException when the tier is out of range
     */
    public static int targetSizeMilli(int tier) {
        if (tier < 0 || tier > DEATHMATCH_TIER) {
            throw new IllegalArgumentException("tier outside 0..6: " + tier);
        }
        if (tier == 0) {
            return INITIAL_SIZE_MILLI;
        }
        if (tier == DEATHMATCH_TIER) {
            return 0;
        }
        int blocks = MAP_SIZE * TIER_PERCENT[tier] / 100;
        if (blocks % 2 == 0) {
            // The even-boundary rule: every ring covers an odd number of blocks.
            blocks--;
        }
        return blocks * MILLI;
    }

    /**
     * The out-of-zone base damage of one tier, the legacy {@code zone/damage/set_base}.
     *
     * @param tier 1..6
     * @return the base damage
     * @throws IllegalArgumentException when the tier is out of range
     */
    public static int baseDamage(int tier) {
        if (tier < 1 || tier > DEATHMATCH_TIER) {
            throw new IllegalArgumentException("base damage exists for tiers 1..6, got " + tier);
        }
        return TIER_BASE_DAMAGE[tier];
    }

    /**
     * The shrink duration of one tier in ticks: {@code cfg_s0..s4 * 20}, tier 6 fixed at 1200.
     *
     * @param tier 1..6
     * @return the duration in ticks
     * @throws IllegalArgumentException when the tier is out of range
     */
    public static int shrinkTicks(int tier) {
        if (tier < 1 || tier > DEATHMATCH_TIER) {
            throw new IllegalArgumentException("shrink exists for tiers 1..6, got " + tier);
        }
        if (tier == DEATHMATCH_TIER) {
            return DEATHMATCH_TICKS;
        }
        return TIER_SHRINK_SECONDS[tier] * 20;
    }

    /**
     * Chooses the next ring: ten random centres inside the current ring and the map, else the anchor.
     *
     * <p>The legacy samples in block coordinates, so the candidate centre is always a block centre, and
     * it clamps the sampling range to the map bounds before drawing - a target ring that could not fit
     * inside the map is never sampled. When ten candidates are rejected (or the range is empty) the
     * fallback keeps the anchor and only shrinks.</p>
     *
     * @param anchorX the opening anchor block x
     * @param anchorZ the opening anchor block z
     * @param currentSizeMilli the current ring size
     * @param tier 1..6
     * @param seed the planning seed; the same seed always picks the same candidate
     * @return the next ring
     * @throws IllegalArgumentException when the current size is smaller than the target
     */
    public static Ring plan(int anchorX, int anchorZ, int currentSizeMilli, int tier, long seed) {
        int targetMilli = targetSizeMilli(tier);
        if (tier == DEATHMATCH_TIER) {
            return new Ring(centerOf(anchorX), centerOf(anchorZ), 0);
        }
        if (currentSizeMilli < targetMilli) {
            throw new IllegalArgumentException("the current ring (" + currentSizeMilli
                    + ") is already smaller than tier " + tier + " (" + targetMilli + ")");
        }
        int targetBlocks = targetMilli / MILLI;
        int half = (currentSizeMilli / MILLI - targetBlocks) / 2;
        int mapOff = (targetBlocks - 1) / 2;
        int mapLo = MAP_MIN + mapOff;
        int mapHi = MAP_MAX - mapOff;
        int lo = Math.max(anchorX - half, mapLo);
        int hi = Math.min(anchorX + half, mapHi);
        if (lo > hi) {
            return new Ring(centerOf(anchorX), centerOf(anchorZ), targetMilli);
        }
        Random random = new Random(seed);
        for (int attempt = 0; attempt < PLANNER_ATTEMPTS; attempt++) {
            int candidateX = lo + random.nextInt(hi - lo + 1);
            int candidateZ = lo + random.nextInt(hi - lo + 1);
            boolean insideCurrent = Math.abs(candidateX - anchorX) <= half
                    && Math.abs(candidateZ - anchorZ) <= half;
            if (insideCurrent) {
                return new Ring(centerOf(candidateX), centerOf(candidateZ), targetMilli);
            }
        }
        // Fallback: keep the anchor, shrink only.
        return new Ring(centerOf(anchorX), centerOf(anchorZ), targetMilli);
    }

    /** The milli centre of a block centre. */
    private static int centerOf(int block) {
        return (block * 2 + 1) * (MILLI / 2);
    }
}
