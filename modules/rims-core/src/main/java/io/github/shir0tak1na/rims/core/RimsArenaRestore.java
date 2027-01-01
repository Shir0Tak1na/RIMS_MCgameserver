package io.github.shir0tak1na.rims.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Pre-arena restore: puts one participant, or every participant of a finished round, back where the
 * arena took them from.
 *
 * <h2>Why the orchestration is separate</h2>
 * <p>Restoring is three ordered world operations - the inventory image, then the position and
 * rotation, then the game mode - around a memory record. The record and the decision live here; the
 * server side arrives as {@link Effects}, exactly like {@link RimsEliminationEffects} and
 * {@link RimsRespawnEffects}. The order is data ({@link #RESTORE_ORDER}) rather than statement order,
 * so a plain JUnit test can pin it: the items must come back before the teleport, because a teleport
 * closes the open container and moves the player relative to the destination, and the game mode comes
 * last, because {@code SPECTATOR} has to be lifted only once the player is already standing at the
 * origin.</p>
 *
 * <h2>Contract</h2>
 * <ul>
 *   <li>{@code /pubbgame leave} before the round and {@code /pubbgame stop} both restore. A leave
 *       during the round is an elimination instead: the participant keeps spectating until the round
 *       ends and is restored by that {@code stop}, which is why this class is called for every roster
 *       participant and not only for the survivors;</li>
 *   <li>a participant without a snapshot is left alone and reported as
 *       {@link Outcome#NO_SNAPSHOT} - it is not an error: a player may leave without ever having
 *       joined, or a snapshot may already have been consumed by an earlier leave;</li>
 *   <li>an offline participant keeps the snapshot, because the state it holds is the only way back
 *       once that player reconnects; the call reports {@link Outcome#OFFLINE} and warns;</li>
 *   <li>a restore that fails partially still returns the snapshot and reports
 *       {@link Outcome#PARTIAL}: the failed step is logged at WARN and the remaining steps are still
 *       attempted, so a missing origin dimension does not also swallow the game mode.</li>
 * </ul>
 *
 * <p>Pure Java: no Minecraft type is imported. Server thread only, like {@link RimsMatchOffice}.</p>
 */
final class RimsArenaRestore {
    private static final Logger LOGGER = LoggerFactory.getLogger(RimsCore.MOD_ID);

    /** The three ordered world operations of one restore. */
    enum Step {
        /** Hand the saved inventory image back, dropping whatever no longer fits. */
        ITEMS,
        /** Return to the origin dimension, coordinates and rotation. */
        POSITION,
        /** Re-apply the origin game mode, lifting {@code SPECTATOR} last. */
        GAME_MODE
    }

    /** The order every restore runs in; items first, game mode last. */
    static final List<Step> RESTORE_ORDER = List.of(Step.ITEMS, Step.POSITION, Step.GAME_MODE);

    /** What one restore did, so the caller logs the right line and never has to guess. */
    enum Outcome {
        /** The player had no snapshot; nothing was touched. */
        NO_SNAPSHOT,
        /** The player is offline; the snapshot is kept for the reconnect. */
        OFFLINE,
        /** Every step succeeded and the snapshot is gone. */
        RESTORED,
        /** At least one step failed; the rest were still attempted and the snapshot is gone. */
        PARTIAL;

        /** Whether the player is back at the recorded origin. */
        boolean restored() {
            return this == RESTORED;
        }

        /** Whether there simply was nothing to restore. */
        boolean snapshotMissing() {
            return this == NO_SNAPSHOT;
        }
    }

    /**
     * What one {@link #restoreAll} did, so {@code /pubbgame stop} can log a count and name the
     * participants it could not put back.
     *
     * @param restored participants fully restored by this call
     * @param total participants the caller asked for
     * @param skipped participants that were not fully restored, in roster order
     */
    record Summary(int restored, int total, List<String> skipped) {
        Summary {
            if (restored < 0 || total < 0 || restored > total) {
                throw new IllegalArgumentException("restored must be between 0 and total, got "
                        + restored + " of " + total);
            }
            skipped = List.copyOf(skipped);
        }

        /** Whether every requested participant is back at their origin. */
        boolean complete() {
            return restored == total;
        }

        /** The skipped ids as {@code a,b}, or {@code none}. */
        String skipList() {
            return skipped.isEmpty() ? "none" : String.join(",", skipped);
        }

        /** {@code restored=1/2 skipped=bob}, the shape a live-server log line can be grepped for. */
        String describe() {
            return "restored=" + restored + "/" + total + " skipped=" + skipList();
        }
    }

    /**
     * The server-side half of one restore.
     *
     * <p>Every method reports whether its step happened, so the orchestration can warn about the
     * failed ones and keep going instead of aborting half-way through a restore. All ids are resolved
     * per call, so a participant who disconnected between two steps is reported offline instead of
     * throwing.</p>
     *
     * @param <P> the inventory image type carried by the snapshot
     */
    interface Effects<P> {
        /** Whether the participant is online right now. */
        boolean online(String id);

        /** Hands the saved inventory image back; {@code false} when it could not be applied. */
        boolean restoreItems(String id, P items);

        /** Moves the participant to the recorded dimension, position and rotation. */
        boolean restorePosition(String id, String dimensionId, double x, double y, double z,
                float yaw, float pitch);

        /** Re-applies the recorded game mode. */
        boolean restoreGameMode(String id, String gameMode);
    }

    private RimsArenaRestore() {
    }

    /**
     * Restores one participant from the store, in {@link #RESTORE_ORDER}.
     *
     * @param store the snapshots of this server run
     * @param id participant id
     * @param effects the server-side half of the restore
     * @param <P> inventory image type
     * @return what the restore did; {@link Outcome#NO_SNAPSHOT} when the player had none
     * @throws NullPointerException when any argument is {@code null}
     * @throws IllegalArgumentException when {@code id} is blank
     */
    static <P> Outcome restore(RimsArenaSnapshotStore<P> store, String id, Effects<P> effects) {
        Objects.requireNonNull(store, "store");
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(effects, "effects");
        Optional<RimsArenaSnapshotStore.Snapshot<P>> held = store.snapshot(id);
        if (held.isEmpty()) {
            return Outcome.NO_SNAPSHOT;
        }
        if (!effects.online(id)) {
            // Keep the record: the origin is the only way back once that player reconnects.
            LOGGER.warn("[RIMS] {} cannot restore participant {}: the player is offline; the pre-arena"
                    + " snapshot is kept", RimsCore.MOD_ID, id);
            return Outcome.OFFLINE;
        }
        RimsArenaSnapshotStore.Snapshot<P> snapshot = store.remove(id).orElseThrow();
        boolean failed = false;
        for (Step step : RESTORE_ORDER) {
            boolean applied = switch (step) {
                case ITEMS -> itemsStep(id, snapshot, effects);
                case POSITION -> effects.restorePosition(id, snapshot.dimensionId(), snapshot.x(),
                        snapshot.y(), snapshot.z(), snapshot.yaw(), snapshot.pitch());
                case GAME_MODE -> effects.restoreGameMode(id, snapshot.gameMode());
            };
            if (!applied) {
                failed = true;
                LOGGER.warn("[RIMS] {} pre-arena restore: step {} failed for participant {} (origin {})",
                        RimsCore.MOD_ID, step, id, snapshot.describe());
            }
        }
        if (failed) {
            LOGGER.warn("[RIMS] {} pre-arena restore incomplete for participant {}: origin {}; the"
                    + " player stays where they are", RimsCore.MOD_ID, id, snapshot.describe());
            return Outcome.PARTIAL;
        }
        LOGGER.info("[RIMS] {} pre-arena restore done for participant {}: origin {}",
                RimsCore.MOD_ID, id, snapshot.describe());
        return Outcome.RESTORED;
    }

    /**
     * The inventory step, skipped when the backpack was never emptied.
     *
     * <p>A refused arena teleport keeps the snapshot and leaves the items on the player, so restoring
     * the saved image here would hand out a second copy of every stack. The snapshot flag is the
     * record of what actually happened, not of what was intended.</p>
     *
     * @param id participant id
     * @param snapshot the consumed pre-arena record
     * @param effects the server-side half of the restore
     * @param <P> inventory image type
     * @return {@code true} when the items are back or never had to be given back
     */
    private static <P> boolean itemsStep(String id, RimsArenaSnapshotStore.Snapshot<P> snapshot,
            Effects<P> effects) {
        if (!snapshot.itemsIsolated()) {
            LOGGER.info("[RIMS] {} pre-arena restore: the backpack of {} was never taken, so the"
                    + " inventory step is skipped", RimsCore.MOD_ID, id);
            return true;
        }
        return effects.restoreItems(id, snapshot.payload());
    }

    /**
     * Restores every id in order, for {@code /pubbgame stop}: the roster is about to be cleared, so
     * the caller passes the ids it read before clearing.
     *
     * <p>An id without a snapshot, or one whose player is offline, is skipped with the same warning
     * {@link #restore} logs; one failing participant never stops the others.</p>
     *
     * @param store the snapshots of this server run
     * @param ids participant ids, in roster order
     * @param effects the server-side half of the restore
     * @param <P> inventory image type
     * @return how many participants were fully restored plus the ones that were not
     * @throws NullPointerException when any argument is {@code null}
     */
    static <P> Summary restoreAll(RimsArenaSnapshotStore<P> store, Collection<String> ids,
            Effects<P> effects) {
        Objects.requireNonNull(store, "store");
        Objects.requireNonNull(ids, "ids");
        Objects.requireNonNull(effects, "effects");
        int restored = 0;
        List<String> skipped = new ArrayList<>();
        for (String id : ids) {
            if (restore(store, id, effects).restored()) {
                restored++;
            } else {
                skipped.add(id);
            }
        }
        Summary summary = new Summary(restored, ids.size(), skipped);
        LOGGER.info("[RIMS] {} pre-arena restore finished for {} of {} participant(s): {}",
                RimsCore.MOD_ID, restored, ids.size(), summary.describe());
        return summary;
    }
}
