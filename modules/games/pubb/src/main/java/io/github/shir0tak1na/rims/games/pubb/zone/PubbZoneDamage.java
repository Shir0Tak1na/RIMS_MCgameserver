package io.github.shir0tak1na.rims.games.pubb.zone;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Accumulates how long each player has been outside the ring and applies the damage model.
 *
 * <h2>Cadence</h2>
 * <p>{@link PubbZoneExposure} answers "what percentage of the base this encounter is"; this class
 * decides when an encounter happens: every {@link #DAMAGE_INTERVAL_TICKS} ticks a player who is
 * outside takes that percentage of the tier's base damage. The interval is deliberately coarse - the
 * legacy applied it every tick at 1%..3%, which is the same shape at a twentieth of the rate.</p>
 *
 * <h2>Reset</h2>
 * <p>Stepping back inside zeroes the player's timer, so the time contribution starts again; the
 * distance contribution is zero inside by definition.</p>
 *
 * <p>Pure Java: no Minecraft type is imported.</p>
 */
public final class PubbZoneDamage {
    /** Ticks between two damage applications: one second. */
    public static final int DAMAGE_INTERVAL_TICKS = 20;

    /** Consecutive outside ticks per player. */
    private final Map<UUID, Integer> outsideTicks = new HashMap<>();

    /**
     * Observes one player for one tick.
     *
     * @param id the player id
     * @param outside whether the player is outside the ring
     * @param distanceBeyond how far beyond the edge, in blocks
     * @param tier the current tier, 1..6
     * @return the damage to apply this tick, zero when inside or when the interval is not due
     * @throws NullPointerException when {@code id} is {@code null}
     */
    public double observe(UUID id, boolean outside, double distanceBeyond, int tier) {
        Objects.requireNonNull(id, "id");
        if (!outside) {
            outsideTicks.remove(id);
            return 0.0D;
        }
        int ticks = outsideTicks.merge(id, 1, Integer::sum);
        if (ticks % DAMAGE_INTERVAL_TICKS != 0) {
            return 0.0D;
        }
        return PubbZoneExposure.damage(PubbZonePlan.baseDamage(tier), ticks, distanceBeyond);
    }

    /**
     * How long a player has been outside, in ticks.
     *
     * @param id the player id
     * @return the ticks, zero when inside or unknown
     */
    public int outsideTicks(UUID id) {
        return outsideTicks.getOrDefault(id, 0);
    }

    /**
     * Forgets one player, e.g. when they leave the round.
     *
     * @param id the player id
     */
    public void forget(UUID id) {
        outsideTicks.remove(id);
    }

    /** Forgets every player. */
    public void clear() {
        outsideTicks.clear();
    }
}
