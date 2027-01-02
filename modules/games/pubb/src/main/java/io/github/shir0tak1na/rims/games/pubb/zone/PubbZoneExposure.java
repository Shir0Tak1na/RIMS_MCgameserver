package io.github.shir0tak1na.rims.games.pubb.zone;

/**
 * The out-of-zone damage model: the legacy time accumulation plus the distance bonus.
 *
 * <h2>Percent of base</h2>
 * <p>Every number here is a percentage of the tier's base damage: {@code 100} is "original damage".
 * The legacy per-application formula was {@code base * (0.01 + 0.0000025 * exposure)} with exposure
 * capped at 8000, i.e. exactly <b>1%..3%</b> of the base, so the time rule below is the same curve
 * written in seconds: one percent every two seconds, 300% after 400 s.</p>
 *
 * <h2>The rules (confirmed 2027-01-02)</h2>
 * <ul>
 *   <li>time: {@code +0.5%} per second, capped at <b>300%</b> (reached after 400 s);</li>
 *   <li>distance: {@code +5%} per block beyond the ring edge, capped at <b>300%</b> (40 blocks);</li>
 *   <li>total: {@code time + distance - 100%} added to the base, capped at <b>400%</b> - so a player
 *       far outside a late ring cannot be damaged faster than four times the base.</li>
 * </ul>
 *
 * <p>Pure Java: no Minecraft type is imported.</p>
 */
public final class PubbZoneExposure {
    /** Percent added per second outside the ring: one percent every two seconds. */
    public static final double TIME_PERCENT_PER_SECOND = 0.5D;

    /** Seconds outside the ring that reach the time cap. */
    public static final double TIME_CAP_SECONDS = 400.0D;

    /** The time contribution's cap: 300%. */
    public static final double TIME_CAP_PERCENT = 300.0D;

    /** Percent added per block beyond the ring edge. */
    public static final double DISTANCE_PERCENT_PER_BLOCK = 5.0D;

    /** The distance contribution's cap: 300% (40 blocks). */
    public static final double DISTANCE_CAP_PERCENT = 300.0D;

    /** The hard ceiling of every contribution together: 400%. */
    public static final double TOTAL_CAP_PERCENT = 400.0D;

    /** Ticks per second, the conversion for the tick-based call. */
    private static final double TICKS_PER_SECOND = 20.0D;

    private PubbZoneExposure() {
    }

    /**
     * The damage percentage of one encounter.
     *
     * @param outsideTicks how long the player has been outside the ring, in ticks
     * @param distanceBeyondEdge distance beyond the nearest ring edge in blocks, {@code 0} inside
     * @return the percentage of the base damage, {@code 100..400}
     * @throws IllegalArgumentException when a duration is negative
     */
    public static double percent(long outsideTicks, double distanceBeyondEdge) {
        if (outsideTicks < 0L) {
            throw new IllegalArgumentException("outsideTicks must not be negative: " + outsideTicks);
        }
        double seconds = outsideTicks / TICKS_PER_SECOND;
        double timePercent = Math.min(TIME_CAP_PERCENT, 100.0D + TIME_PERCENT_PER_SECOND * seconds);
        double blocks = Math.max(0.0D, distanceBeyondEdge);
        double distancePercent = Math.min(DISTANCE_CAP_PERCENT,
                100.0D + DISTANCE_PERCENT_PER_BLOCK * blocks);
        // Additive: each rule adds its own bonus to the base, then the total is capped at 400%.
        return Math.min(TOTAL_CAP_PERCENT, timePercent + distancePercent - 100.0D);
    }

    /**
     * The damage of one encounter.
     *
     * @param baseDamage the tier's base damage
     * @param outsideTicks how long the player has been outside the ring, in ticks
     * @param distanceBeyondEdge distance beyond the nearest ring edge in blocks
     * @return the damage, {@code baseDamage * percent / 100}
     * @throws IllegalArgumentException when the base damage is negative
     */
    public static double damage(double baseDamage, long outsideTicks, double distanceBeyondEdge) {
        if (baseDamage < 0.0D) {
            throw new IllegalArgumentException("base damage must not be negative: " + baseDamage);
        }
        return baseDamage * percent(outsideTicks, distanceBeyondEdge) / 100.0D;
    }
}
