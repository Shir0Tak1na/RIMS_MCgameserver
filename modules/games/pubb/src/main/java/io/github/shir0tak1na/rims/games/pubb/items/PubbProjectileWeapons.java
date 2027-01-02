package io.github.shir0tak1na.rims.games.pubb.items;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/**
 * Which weapon fired which projectile: the qilin bow's identity, recorded per shot (R-001).
 *
 * <h2>Why the shot has to be recorded</h2>
 * <p>The interference adapter used to read the attacker's main hand when the damage landed. For a bow
 * that is the wrong moment: an arrow flies for a second or two, and swapping items inside that window
 * either dropped the qilin effect or, worse, moved it onto a plain arrow - the hit was attributed to
 * whatever the shooter happened to hold when it landed. The weapon belongs to the shot, so it is
 * recorded when the projectile appears and read when it lands ({@link PubbInterferenceRules#hitTool}).</p>
 *
 * <h2>Lifetime</h2>
 * <ul>
 *   <li>keyed by the projectile UUID, so two shooters firing at the same tick cannot be confused;</li>
 *   <li>the record is dropped when the projectile unloads, so a landed arrow or one that leaves the
 *       arena leaves nothing behind;</li>
 *   <li>a shot older than {@link #MAX_AGE_TICKS} is ignored and pruned on the next lookup, which also
 *       covers a projectile that never produced an unload callback (chunk unloaded without an event,
 *       entity removed by a command);</li>
 *   <li>nothing is persisted: projectiles do not survive a restart, so neither does the record, and
 *       the tracker starts empty with every server run.</li>
 * </ul>
 *
 * <p>Pure Java and server-thread only, like the rest of the pubb runtime. Not thread-safe on purpose:</p>
 * <p>the adapter's event callbacks are the only callers.</p>
 */
public final class PubbProjectileWeapons {
    /**
     * How long a recorded shot stays valid.
     *
     * <p>Sixty seconds at twenty ticks per second: far longer than any arrow can fly, short enough
     * that a missed unload callback cannot accumulate records for a whole round.</p>
     */
    public static final long MAX_AGE_TICKS = 1200L;

    /**
     * One recorded shot.
     *
     * @param shooter the player that fired it
     * @param tool the weapon that fired it
     * @param tick the server tick the projectile appeared on
     */
    public record Shot(UUID shooter, PubbInterferenceRules.Tool tool, long tick) {
        public Shot {
            Objects.requireNonNull(shooter, "shooter");
            Objects.requireNonNull(tool, "tool");
            if (tick < 0L) {
                throw new IllegalArgumentException("tick must not be negative, got " + tick);
            }
        }
    }

    /** Shots by projectile id, in the order they were fired. */
    private final Map<UUID, Shot> shots = new LinkedHashMap<>();

    /**
     * Records the weapon a projectile was fired with.
     *
     * @param projectile the projectile id
     * @param shooter the shooter id
     * @param tool the weapon that fired it
     * @param tick the server tick the projectile appeared on
     * @throws NullPointerException when an argument is {@code null}
     * @throws IllegalArgumentException when {@code tick} is negative
     */
    public void fired(UUID projectile, UUID shooter, PubbInterferenceRules.Tool tool, long tick) {
        Objects.requireNonNull(projectile, "projectile");
        shots.put(projectile, new Shot(shooter, tool, tick));
    }

    /**
     * The weapon recorded for one projectile, empty when there is none or the record is stale.
     *
     * <p>A stale record is removed here rather than in a sweeper, so the lookup that notices it is
     * also the one that pays for it.</p>
     *
     * @param projectile the projectile id
     * @param nowTick the current server tick
     * @return the weapon that fired that projectile, empty for an untracked or stale shot
     * @throws NullPointerException when {@code projectile} is {@code null}
     */
    public Optional<PubbInterferenceRules.Tool> toolOf(UUID projectile, long nowTick) {
        Objects.requireNonNull(projectile, "projectile");
        Shot shot = shots.get(projectile);
        if (shot == null) {
            return Optional.empty();
        }
        if (nowTick - shot.tick() > MAX_AGE_TICKS) {
            shots.remove(projectile);
            return Optional.empty();
        }
        return Optional.of(shot.tool());
    }

    /**
     * The whole record of one shot, for a log line that names the shooter.
     *
     * @param projectile the projectile id
     * @return the record, empty when the projectile was never tracked
     * @throws NullPointerException when {@code projectile} is {@code null}
     */
    public Optional<Shot> shotOf(UUID projectile) {
        Objects.requireNonNull(projectile, "projectile");
        return Optional.ofNullable(shots.get(projectile));
    }

    /**
     * Forgets one projectile; called when it unloads or when its spawn turned out not to be a shot.
     *
     * @param projectile the projectile id
     * @return {@code true} when a record was dropped
     * @throws NullPointerException when {@code projectile} is {@code null}
     */
    public boolean forgotten(UUID projectile) {
        Objects.requireNonNull(projectile, "projectile");
        return shots.remove(projectile) != null;
    }

    /**
     * Drops every stale record.
     *
     * @param nowTick the current server tick
     * @return how many records were dropped
     */
    public int prune(long nowTick) {
        int before = shots.size();
        shots.values().removeIf(shot -> nowTick - shot.tick() > MAX_AGE_TICKS);
        return before - shots.size();
    }

    /** How many shots this tracker is holding, for a log line or a test. */
    public int size() {
        return shots.size();
    }

    /** Forgets every shot; the next server run starts empty. */
    public void clear() {
        shots.clear();
    }

    @Override
    public String toString() {
        return "PubbProjectileWeapons[shots=" + shots.size() + "]";
    }
}
