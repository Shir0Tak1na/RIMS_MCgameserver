package io.github.shir0tak1na.rims.core;

import java.util.Locale;

/**
 * Lifecycle of {@code mapgen v0} within one server run.
 *
 * <h2>Why a state instead of a "last report" flag</h2>
 * <p>The first cut remembered a report and treated any remembered report as "already built". A pass
 * that placed three of four templates therefore locked its own failure in: the missing template could
 * be restored, {@code /pubbgame build} re-run, and the command still answered with the stale
 * three-of-four report. A state makes the difference between "the map is complete" and "the map is
 * only partly there" explicit, and gives the retry rule something to branch on.</p>
 *
 * <p>{@link #IDLE} is also the value before the first pass of a server run;
 * {@code SERVER_STARTED} resets the service back to it. A finished pass is either {@link #BUILT} -
 * every slot is in the world - or {@link #DEGRADED} - at least one slot failed and a later build
 * retries only those slots. Pure Java: no Minecraft type is imported.</p>
 */
enum MapgenState {
    /** No pass has run since {@code SERVER_STARTED}; nothing is known about the arena templates. */
    IDLE,

    /** Every slot is in the world, either placed by the last pass or already placed by an earlier one. */
    BUILT,

    /** At least one slot failed; a plain build retries exactly the failed slots. */
    DEGRADED;

    /** Lower-case label of the command feedback, for example {@code degraded}. */
    String label() {
        return name().toLowerCase(Locale.ROOT);
    }
}
