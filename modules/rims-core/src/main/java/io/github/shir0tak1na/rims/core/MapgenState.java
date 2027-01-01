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
 * {@code SERVER_STARTED} resets the service back to it. A finished pass is {@link #BUILT} - every
 * slot is in the world - {@link #DEGRADED} - at least one slot failed before it reached the world,
 * so a later build retries only those slots - or {@link #REBUILD_REQUIRED} - a slot failed while
 * writing and the arena may hold a partial template, which only a rebuild can settle. Pure Java: no
 * Minecraft type is imported.</p>
 */
enum MapgenState {
    /** No pass has run since {@code SERVER_STARTED}; nothing is known about the arena templates. */
    IDLE,

    /** Every slot is in the world, either placed by the last pass or already placed by an earlier one. */
    BUILT,

    /**
     * At least one slot failed cleanly - it never reached the world - so a plain build retries
     * exactly those slots and nothing else.
     */
    DEGRADED,

    /**
     * At least one slot failed while writing, so the arena may hold part of that template.
     *
     * <p>A plain build refuses to touch such a world: retrying the slot would either place the
     * template into its own leftovers or leave the leftovers in place and report a map that is not
     * the one it claims. Only {@code /pubbgame rebuild}, which replays every slot and overwrites,
     * clears the state.</p>
     */
    REBUILD_REQUIRED;

    /** Lower-case label of the command feedback, for example {@code degraded}. */
    String label() {
        return name().toLowerCase(Locale.ROOT);
    }
}
