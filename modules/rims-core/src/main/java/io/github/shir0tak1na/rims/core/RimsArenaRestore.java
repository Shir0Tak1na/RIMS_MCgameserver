package io.github.shir0tak1na.rims.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Pre-arena restore: puts one participant, or every participant of a finished round, back where the
 * arena took them from.
 *
 * <h2>Why the orchestration is separate</h2>
 * <p>Restoring is four ordered world operations - the position and rotation, then the purge of the
 * match backpack, then the inventory image, then the game mode - around a memory record. The record
 * and the decision live here; the server side arrives as {@link Effects}, exactly like
 * {@link RimsEliminationEffects} and {@link RimsRespawnEffects}. The order is data
 * ({@link #RESTORE_ORDER}) rather than statement order, so a plain JUnit test can pin it.</p>
 *
 * <h2>Why the position comes first</h2>
 * <p>The earlier order restored the items first, in the arena the participant was standing in. When
 * the lobby backpack no longer fitted between the round's loot, the overflow was dropped into
 * {@code rims:arena} - and the {@code resetArena} of the very {@code /pubbgame stop} that restored
 * them deleted those dropped entities. Teleporting first puts every overflow stack at the origin, in
 * a world the arena reset never touches, and it keeps a failed teleport from handing items back
 * somewhere that can destroy them. The game mode stays last, because {@code SPECTATOR} has to be
 * lifted only once the participant is already standing at the origin.</p>
 *
 * <h2>Why the match backpack is purged (D-01)</h2>
 * <p>D-01 was decided as full isolation: a participant may not carry the round's loot out of the
 * arena. The purge therefore clears the current backpack - the same {@code 41} slots the snapshot
 * covers, no more and no less - after the participant is back at the origin and before the saved
 * image returns. Restoring first would leave the round's loot in exactly the slots the saved stacks
 * need, which is the state in which the old code dropped those stacks out into the world. A record
 * whose backpack the round never took (a refused teleport) is never purged: that backpack is the
 * participant's own, and clearing it would destroy the items the record exists to protect.</p>
 *
 * <h2>Why a restore can be resumed</h2>
 * <p>A restore is not atomic: four world operations that each can fail on their own. The earlier
 * code removed the snapshot before the first step, so a failure anywhere lost both the record and
 * whatever had not been applied yet. Each step is therefore marked on the snapshot as soon as it
 * reported success, and the snapshot is only dropped after the last one. A retry reads those marks,
 * skips what already happened, and finishes the rest - which is what keeps a repeated
 * {@code /pubbgame leave}, {@code stop}, respawn or login restore from handing the same stacks out
 * twice.</p>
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
 *   <li>a participant who cannot take the state back right now - dead, on the death screen, already
 *       removed - keeps the snapshot too: writing stacks into a body the respawn bookkeeping is about
 *       to replace loses them. The call reports {@link Outcome#DEFERRED} and the respawn or login
 *       path retries;</li>
 *   <li>two overlapping restores of the same participant never run: the second reports
 *       {@link Outcome#BUSY}, so {@code leave}, {@code stop}, a death and a shutdown cannot each hand
 *       the same snapshot over;</li>
 *   <li>a restore whose step fails reports {@link Outcome#PARTIAL}, logs that step at WARN, stops the
 *       chain there and keeps the snapshot with the marks it already has.</li>
 * </ul>
 *
 * <p>Pure Java: no Minecraft type is imported. Server thread only, like {@link RimsMatchOffice}.</p>
 */
final class RimsArenaRestore {
    private static final Logger LOGGER = LoggerFactory.getLogger(RimsCore.MOD_ID);

    /** The four ordered world operations of one restore. */
    enum Step {
        /** Return to the origin dimension, coordinates and rotation. */
        POSITION,
        /**
         * Discard the match backpack - the same 41 slots the snapshot covers - so the round's loot
         * cannot leave with the participant (D-01). Skipped when the round never took the backpack.
         */
        PURGE,
        /** Hand the saved inventory image back, dropping whatever no longer fits at the origin. */
        ITEMS,
        /** Re-apply the origin game mode, lifting {@code SPECTATOR} last. */
        GAME_MODE
    }

    /** The order every restore runs in; the position first, the purge next, the game mode last. */
    static final List<Step> RESTORE_ORDER =
            List.of(Step.POSITION, Step.PURGE, Step.ITEMS, Step.GAME_MODE);

    /**
     * Participants with a restore on the stack right now.
     *
     * <p>One event can trigger several restores of the same participant - a {@code leave} that races
     * a respawn, a {@code stop} during the shutdown restore - and every one of them would start from
     * the same marks. The guard is a plain set because everything in this slice runs on the server
     * thread; the {@code finally} in {@link #restore} keeps a throw from leaving an id locked.</p>
     */
    private static final Set<String> IN_FLIGHT = new HashSet<>();

    /** What one restore did, so the caller logs the right line and never has to guess. */
    enum Outcome {
        /** The player had no snapshot; nothing was touched. */
        NO_SNAPSHOT,
        /** The player is offline; the snapshot is kept for the reconnect. */
        OFFLINE,
        /** The player is dead, removed or on the death screen; the snapshot is kept for the respawn. */
        DEFERRED,
        /** Another restore of this participant is already running; nothing was touched. */
        BUSY,
        /** Every step succeeded and the snapshot is gone. */
        RESTORED,
        /** A step failed; the chain stopped there and the snapshot is kept with its progress. */
        PARTIAL;

        /** Whether the player is back at the recorded origin. */
        boolean restored() {
            return this == RESTORED;
        }

        /** Whether there simply was nothing to restore. */
        boolean snapshotMissing() {
            return this == NO_SNAPSHOT;
        }

        /**
         * Whether the snapshot is still held and a later retry can finish the restore.
         *
         * <p>{@link #OFFLINE} is retryable too - a reconnect is the retry - but it is reported
         * separately because it needs no new trigger.</p>
         *
         * @return {@code true} for {@link #DEFERRED}, {@link #BUSY} and {@link #PARTIAL}
         */
        boolean retryable() {
            return this == DEFERRED || this == BUSY || this == PARTIAL;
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
     * <p>Every method reports whether its step happened, so the orchestration can mark progress and
     * keep the snapshot instead of aborting half-way through a restore. All ids are resolved per
     * call, so a participant who disconnected between two steps is reported offline instead of
     * throwing.</p>
     *
     * @param <P> the inventory image type carried by the snapshot
     */
    interface Effects<P> {
        /** Whether the participant is online right now. */
        boolean online(String id);

        /**
         * Whether the participant can take the state back right now.
         *
         * <p>A dead participant is online but their inventory is about to be replaced by the respawn
         * bookkeeping, so a restore into that body would hand the saved stacks to a player entity
         * that is discarded. Such a participant is {@link Outcome#DEFERRED} instead.</p>
         */
        boolean restorable(String id);

        /**
         * Discards the current, in-match backpack: the same {@code 41} slots the snapshot covers.
         *
         * <p>Called only for a record whose items the round actually took, so whatever is in the
         * backpack at that point is match loot under D-01.</p>
         *
         * @param id participant id
         * @return {@code false} when the backpack could not be cleared
         */
        boolean purgeItems(String id);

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
     * Forgets the in-flight guard; called when a server instance starts.
     *
     * <p>The guard is a {@code finally}-protected set, so it should never leak an id. Clearing it at
     * server start is the A-03 half: a reloaded server in the same JVM must not believe a restore of
     * some player is still running.</p>
     */
    static void forgetInFlight() {
        IN_FLIGHT.clear();
    }

    /**
     * Restores one participant from the store, in {@link #RESTORE_ORDER}, resuming where an earlier
     * attempt stopped.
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
        if (!effects.restorable(id)) {
            // Keep the record: a restore into a dead body loses the stacks the respawn replaces.
            LOGGER.warn("[RIMS] {} cannot restore participant {} yet: the player is dead, removed or"
                    + " still on the death screen; the pre-arena snapshot is kept ({})",
                    RimsCore.MOD_ID, id, held.get().describeProgress());
            return Outcome.DEFERRED;
        }
        if (!IN_FLIGHT.add(id)) {
            LOGGER.warn("[RIMS] {} a pre-arena restore of participant {} is already running; the"
                    + " duplicate call is ignored", RimsCore.MOD_ID, id);
            return Outcome.BUSY;
        }
        try {
            return apply(store, id, effects, held.get());
        } finally {
            IN_FLIGHT.remove(id);
        }
    }

    /**
     * Runs the steps of one restore that are not marked done yet, and drops the record only when all
     * of them are.
     *
     * @param store the snapshots of this server run
     * @param id participant id
     * @param effects the server-side half of the restore
     * @param snapshot the record this restore started from
     * @param <P> inventory image type
     * @return {@link Outcome#RESTORED}, or {@link Outcome#PARTIAL} with the record kept
     */
    private static <P> Outcome apply(RimsArenaSnapshotStore<P> store, String id, Effects<P> effects,
            RimsArenaSnapshotStore.Snapshot<P> snapshot) {
        RimsArenaSnapshotStore.Snapshot<P> state = snapshot;
        if (state.phase() != RimsArenaSnapshotStore.Phase.ISOLATED) {
            LOGGER.info("[RIMS] {} pre-arena restore of participant {} starts at {} (origin {})",
                    RimsCore.MOD_ID, id, state.describeProgress(), state.describe());
        }
        for (Step step : RESTORE_ORDER) {
            if (done(state, step)) {
                LOGGER.info("[RIMS] {} pre-arena restore: step {} of participant {} was already"
                        + " applied; skipping it", RimsCore.MOD_ID, step, id);
                continue;
            }
            if (!applyStep(id, state, step, effects)) {
                LOGGER.warn("[RIMS] {} pre-arena restore: step {} failed for participant {} (origin"
                        + " {}, {}); the snapshot is kept so a retry can resume there",
                        RimsCore.MOD_ID, step, id, snapshot.describe(), state.describeProgress());
                return Outcome.PARTIAL;
            }
            mark(store, id, step);
            state = store.snapshot(id).orElseThrow();
        }
        store.remove(id);
        LOGGER.info("[RIMS] {} pre-arena restore done for participant {}: origin {}",
                RimsCore.MOD_ID, id, snapshot.describe());
        return Outcome.RESTORED;
    }

    /**
     * Whether one step is already recorded as applied on the snapshot.
     *
     * <p>The item step is its own inverse: {@code itemsIsolated} is {@code true} while the saved
     * stacks are in the record and {@code false} once they are back on the player, so 'not isolated'
     * means the step needs no second run - whether the backpack was never taken or was already
     * handed back.</p>
     *
     * @param state the record a restore is working on
     * @param step the step to test
     * @param <P> inventory image type
     * @return {@code true} when the step must be skipped
     */
    private static <P> boolean done(RimsArenaSnapshotStore.Snapshot<P> state, Step step) {
        return switch (step) {
            case POSITION -> state.positionRestored();
            // Nothing of the round's is in the backpack when the record never took it, so there is
            // nothing to purge and the participant's own items must stay where they are.
            case PURGE -> state.itemsPurged() || !state.itemsIsolated();
            case ITEMS -> !state.itemsIsolated();
            case GAME_MODE -> state.gameModeRestored();
        };
    }

    /**
     * Runs one step against the server and reports whether it happened.
     *
     * @param id participant id
     * @param state the record the restore is working on
     * @param step the step to run
     * @param effects the server-side half of the restore
     * @param <P> inventory image type
     * @return {@code true} when the step succeeded
     */
    private static <P> boolean applyStep(String id, RimsArenaSnapshotStore.Snapshot<P> state,
            Step step, Effects<P> effects) {
        return switch (step) {
            case POSITION -> effects.restorePosition(id, state.dimensionId(), state.x(), state.y(),
                    state.z(), state.yaw(), state.pitch());
            case PURGE -> effects.purgeItems(id);
            case ITEMS -> itemsStep(id, state, effects);
            case GAME_MODE -> effects.restoreGameMode(id, state.gameMode());
        };
    }

    /**
     * Records one successful step on the snapshot, so a retry resumes after it.
     *
     * @param store the snapshots of this server run
     * @param id participant id
     * @param step the step that just succeeded
     * @param <P> inventory image type
     */
    private static <P> void mark(RimsArenaSnapshotStore<P> store, String id, Step step) {
        switch (step) {
            case POSITION -> store.markPositionRestored(id);
            case PURGE -> store.markItemsPurged(id);
            case ITEMS -> store.markItemsRestored(id);
            case GAME_MODE -> store.markGameModeRestored(id);
        }
    }

    /**
     * The inventory step, skipped when the backpack was never emptied.
     *
     * <p>A refused arena teleport keeps the snapshot and leaves the items on the player, so restoring
     * the saved image here would hand out a second copy of every stack. The snapshot flag is the
     * record of what actually happened, not of what was intended.</p>
     *
     * @param id participant id
     * @param snapshot the pre-arena record being restored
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
     * <p>An id without a snapshot, or one whose player is offline or not restorable right now, is
     * skipped with the same warning {@link #restore} logs; one failing participant never stops the
     * others, and every skipped one keeps its snapshot for the retry.</p>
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
