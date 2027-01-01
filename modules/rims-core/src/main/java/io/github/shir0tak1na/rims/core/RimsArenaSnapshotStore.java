package io.github.shir0tak1na.rims.core;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * In-memory pre-arena state of every participant: where they came from and what they carried.
 *
 * <h2>What a snapshot is</h2>
 * <p>{@code /pubbgame join} isolates a participant from the world they were in: the round owns the
 * arena, so the player is moved to {@code rims:arena} and their inventory is emptied for the round.
 * Everything needed to undo that is recorded here exactly once per player - the origin dimension, the
 * position and rotation, the game mode and a copy of the whole inventory image. {@link RimsArenaService}
 * fills the copy from a {@link net.minecraft.server.level.ServerPlayer}; this class never touches a
 * Minecraft type, so the whole record/repeat/remove matrix is exercised by a plain JUnit test.</p>
 *
 * <h2>Payload</h2>
 * <p>The payload is generic on purpose: the live composition root uses an {@code ItemStack[]} image
 * of the {@code 36 + 4 + 1} inventory slots, while a test uses a value it can compare. The store
 * never reads or copies it, which keeps the item bookkeeping in one place ({@link RimsArenaService})
 * and the bookkeeping of the records here.</p>
 *
 * <h2>Not persisted</h2>
 * <p>This is a memory map, not player data: a server crash or restart loses every snapshot, and the
 * affected players stay in the arena. That limit is documented in {@code KNOWN_LIMITS.md} and is
 * deliberate - persisting a per-round world state would need the round to survive a restart, which
 * the single-dimension slice does not support.</p>
 *
 * <h2>Rules</h2>
 * <ul>
 *   <li>the first snapshot of a player wins: {@link #captureIfAbsent} never overwrites, so a repeated
 *       {@code join} or a {@code go} that moves an already-recorded participant again cannot replace
 *       the origin with an arena position;</li>
 *   <li>a snapshot is removed when it is restored, so the record cannot outlive the state it holds;</li>
 *   <li>but only once that restore actually finished: each of the four restore steps - position, purge,
 *       items, game mode - is marked on the record when it succeeds, so an interrupted restore leaves
 *       a record a retry can resume instead of an inventory that was handed out twice or lost half
 *       way;</li>
 *   <li>insertion order is preserved, which keeps {@link #ids()} and every log line deterministic.</li>
 * </ul>
 *
 * <p>Not thread-safe; server thread only, like {@link RimsMatchOffice}.</p>
 *
 * @param <P> the inventory image this store carries, opaque to the store itself
 */
final class RimsArenaSnapshotStore<P> {
    /** Storage slots of the vanilla player inventory: the hotbar plus the three main rows. */
    static final int STORAGE_SLOTS = 36;

    /** Armour slots: feet, legs, chest and head. */
    static final int ARMOR_SLOTS = 4;

    /** The one off-hand slot. */
    static final int OFFHAND_SLOTS = 1;

    /** Slots a full player inventory image has: {@code 36 + 4 + 1}. */
    static final int TOTAL_SLOTS = STORAGE_SLOTS + ARMOR_SLOTS + OFFHAND_SLOTS;

    /**
     * Where one saved stack goes when it is restored into an inventory that is no longer empty.
     *
     * <p>A participant who left the arena with loot in hand has that loot in the slots their gear
     * used to occupy. The saved stack then moves to any free slot instead of overwriting it, and when
     * the inventory is full the stack is dropped into the world rather than deleted.</p>
     */
    enum ItemPlacement {
        /** The saved slot is still empty: restore exactly there. */
        ORIGINAL_SLOT,
        /** The saved slot is taken, but the inventory has room elsewhere: merge or add anywhere. */
        OTHER_SLOT,
        /** Nothing fits: drop the stack and warn. */
        DROP
    }

    /**
     * Where one held record is in the round trip, derived from its four progress flags.
     *
     * <p>The flags are written one step at a time, after that step reported success, so this phase is
     * a fact about the player and not an intention: a record that still exists in
     * {@link #RESTORING} means at least one step was applied and at least one was not, which is
     * exactly the state a retry has to resume from instead of starting over.</p>
     */
    enum Phase {
        /** Nothing was applied yet, and the backpack may still be on the player (a refused teleport). */
        CAPTURED,
        /** The backpack was taken into this record and no restore step has run. */
        ISOLATED,
        /** At least one restore step succeeded and at least one did not: the record must be resumed. */
        RESTORING,
        /** Every step succeeded; the record is only kept for the one call that removes it. */
        RESTORED
    }

    /**
     * One player state captured before the arena teleport.
     *
     * @param dimensionId origin dimension id, e.g. {@code minecraft:overworld}
     * @param x origin x, blocks
     * @param y origin y, blocks
     * @param z origin z, blocks
     * @param yaw origin yaw, degrees
     * @param pitch origin pitch, degrees
     * @param gameMode origin game mode name, e.g. {@code SURVIVAL}
     * @param payload the inventory image, opaque to this store
     * @param itemsIsolated whether the backpack was actually emptied for this snapshot; a teleport
     *        that never happened leaves it {@code false}, and the restore then must not hand the
     *        same items over a second time
     * @param itemsPurged whether the match backpack was already discarded before the saved image came
     *        back; the D-01 decision is full isolation, so whatever a participant carries out of the
     *        arena is match loot and must not leave with them. A record whose backpack was never taken
     *        is never purged, because that backpack is the participant's own
     * @param positionRestored whether the participant is already back at the recorded origin
     * @param gameModeRestored whether the recorded game mode was already re-applied
     * @param <P> payload type
     */
    record Snapshot<P>(String dimensionId, double x, double y, double z, float yaw, float pitch,
            String gameMode, P payload, boolean itemsIsolated, boolean itemsPurged,
            boolean positionRestored, boolean gameModeRestored) {
        Snapshot {
            Objects.requireNonNull(dimensionId, "dimensionId");
            Objects.requireNonNull(gameMode, "gameMode");
            Objects.requireNonNull(payload, "payload");
            if (dimensionId.isBlank()) {
                throw new IllegalArgumentException("dimensionId must not be blank");
            }
            if (gameMode.isBlank()) {
                throw new IllegalArgumentException("gameMode must not be blank");
            }
            if (!Double.isFinite(x) || !Double.isFinite(y) || !Double.isFinite(z)
                    || !Float.isFinite(yaw) || !Float.isFinite(pitch)) {
                throw new IllegalArgumentException("a snapshot position must be finite");
            }
        }

        /**
         * A snapshot whose backpack was taken and whose restore has not started, the ordinary case.
         *
         * @param dimensionId origin dimension id
         * @param x origin x
         * @param y origin y
         * @param z origin z
         * @param yaw origin yaw
         * @param pitch origin pitch
         * @param gameMode origin game mode name
         * @param payload the inventory image
         */
        Snapshot(String dimensionId, double x, double y, double z, float yaw, float pitch,
                String gameMode, P payload) {
            this(dimensionId, x, y, z, yaw, pitch, gameMode, payload, true, false, false, false);
        }

        /**
         * A snapshot of a known isolation state and with no restore step applied yet; a refused
         * teleport records {@code itemsIsolated=false} because the backpack stayed on the player.
         *
         * @param dimensionId origin dimension id
         * @param x origin x
         * @param y origin y
         * @param z origin z
         * @param yaw origin yaw
         * @param pitch origin pitch
         * @param gameMode origin game mode name
         * @param payload the inventory image
         * @param itemsIsolated whether the backpack of the snapshot is empty in the world
         */
        Snapshot(String dimensionId, double x, double y, double z, float yaw, float pitch,
                String gameMode, P payload, boolean itemsIsolated) {
            this(dimensionId, x, y, z, yaw, pitch, gameMode, payload, itemsIsolated, false, false,
                    false);
        }

        /**
         * The same record with a different isolation flag; a refused teleport keeps the record but
         * leaves the backpack on the player.
         *
         * @param isolated whether the backpack of the snapshot is empty in the world
         * @return a copy carrying that flag
         */
        Snapshot<P> withItemsIsolated(boolean isolated) {
            if (isolated == itemsIsolated) {
                return this;
            }
            return new Snapshot<>(dimensionId, x, y, z, yaw, pitch, gameMode, payload, isolated,
                    itemsPurged, positionRestored, gameModeRestored);
        }

        /**
         * The same record with the purge step marked done; the match backpack has been discarded and
         * the saved image may now come back without leaving round loot behind.
         *
         * @param purged whether the match backpack was already discarded
         * @return a copy carrying that flag
         */
        Snapshot<P> withItemsPurged(boolean purged) {
            if (purged == itemsPurged) {
                return this;
            }
            return new Snapshot<>(dimensionId, x, y, z, yaw, pitch, gameMode, payload, itemsIsolated,
                    purged, positionRestored, gameModeRestored);
        }

        /**
         * The same record with the position step marked done or undone.
         *
         * @param restored whether the participant already stands at the recorded origin
         * @return a copy carrying that flag
         */
        Snapshot<P> withPositionRestored(boolean restored) {
            if (restored == positionRestored) {
                return this;
            }
            return new Snapshot<>(dimensionId, x, y, z, yaw, pitch, gameMode, payload, itemsIsolated,
                    itemsPurged, restored, gameModeRestored);
        }

        /**
         * The same record with the game mode step marked done or undone.
         *
         * @param restored whether the recorded game mode was already re-applied
         * @return a copy carrying that flag
         */
        Snapshot<P> withGameModeRestored(boolean restored) {
            if (restored == gameModeRestored) {
                return this;
            }
            return new Snapshot<>(dimensionId, x, y, z, yaw, pitch, gameMode, payload, itemsIsolated,
                    itemsPurged, positionRestored, restored);
        }

        /**
         * Where this record is in the round trip, derived from its three progress flags.
         *
         * <p>The flags are only ever written in restore order - position, purge, items, game mode - so
         * the combination that means "everything is back" cannot be reached by a half-done step.</p>
         *
         * @return the phase of this record
         */
        Phase phase() {
            if (!itemsIsolated && positionRestored && gameModeRestored) {
                return Phase.RESTORED;
            }
            if (itemsPurged || positionRestored || gameModeRestored) {
                return Phase.RESTORING;
            }
            return itemsIsolated ? Phase.ISOLATED : Phase.CAPTURED;
        }

        /**
         * Whether a restore already applied part of this record, so the player and the record may
         * both hold part of the same state.
         *
         * <p>That is the one state in which the record must neither be dropped nor re-applied from
         * the beginning: a second arena entry would empty the backpack again and a second restore
         * would hand the already restored stacks out twice.</p>
         *
         * @return {@code true} only for {@link Phase#RESTORING}
         */
        boolean partiallyRestored() {
            return phase() == Phase.RESTORING;
        }

        /** {@code dimension at x, y, z yaw=.. pitch=.. mode=..}, the shape every restore log line uses. */
        String describe() {
            return dimensionId + " at " + x + ", " + y + ", " + z
                    + " yaw=" + yaw + " pitch=" + pitch + " mode=" + gameMode;
        }

        /** {@code phase=.. itemsIsolated=.. itemsPurged=.. positionRestored=.. gameModeRestored=..}. */
        String describeProgress() {
            return "phase=" + phase() + " itemsIsolated=" + itemsIsolated
                    + " itemsPurged=" + itemsPurged
                    + " positionRestored=" + positionRestored
                    + " gameModeRestored=" + gameModeRestored;
        }
    }

    /** Snapshots by participant id, in capture order; a player has at most one live origin. */
    private final Map<String, Snapshot<P>> snapshots = new LinkedHashMap<>();

    /**
     * Player UUIDs of the held records, by participant id.
     *
     * <p>The roster still names participants by player name, but a persisted record must survive a
     * rename - which is what A-06 asked for: the durable identity is the UUID, the roster id is only
     * the current spelling of it. The archive writes both, and a reconnect resolves the record by
     * UUID first ({@link #idForUuid(String)}) so a renamed player still finds their backpack.</p>
     */
    private final Map<String, String> uuids = new LinkedHashMap<>();

    /**
     * What to run after every change, so the composition root can persist the records.
     *
     * <p>The listener lives here instead of in the callers because a restore marks progress step by
     * step and a capture, a remove and a clear are all worth persisting: a run that dies between two
     * steps must come back with the marks it had already written.</p>
     */
    private Runnable onChanged = () -> {
    };

    /**
     * Records one snapshot unless the player already has one.
     *
     * <p>First-wins is the whole point: the first record is the pre-arena origin, and every later
     * {@code join} of the same participant happens inside the arena, so overwriting would replace the
     * origin with an arena position and make the restore a no-op that keeps the player where the round
     * put them.</p>
     *
     * @param id participant id
     * @param snapshot the state to remember
     * @return {@code true} when the snapshot was recorded, {@code false} when one already existed
     * @throws NullPointerException when {@code id} or {@code snapshot} is {@code null}
     * @throws IllegalArgumentException when {@code id} is blank
     */
    boolean captureIfAbsent(String id, Snapshot<P> snapshot) {
        return captureIfAbsent(id, null, snapshot);
    }

    /**
     * Records one snapshot together with the player UUID it belongs to.
     *
     * @param id participant id
     * @param uuid player UUID, may be {@code null} for a record that has none
     * @param snapshot the state to remember
     * @return {@code true} when the snapshot was recorded, {@code false} when one already existed
     * @throws NullPointerException when {@code id} or {@code snapshot} is {@code null}
     * @throws IllegalArgumentException when {@code id} is blank
     */
    boolean captureIfAbsent(String id, String uuid, Snapshot<P> snapshot) {
        String checked = requireId(id);
        Objects.requireNonNull(snapshot, "snapshot");
        if (snapshots.containsKey(checked)) {
            return false;
        }
        snapshots.put(checked, snapshot);
        if (uuid != null && !uuid.isBlank()) {
            uuids.put(checked, uuid);
        } else {
            uuids.remove(checked);
        }
        changed();
        return true;
    }

    /**
     * The participant id of the record captured for this UUID, if any.
     *
     * @param uuid player UUID
     * @return the participant id the record is filed under, empty when no record carries that UUID
     */
    Optional<String> idForUuid(String uuid) {
        if (uuid == null || uuid.isBlank()) {
            return Optional.empty();
        }
        for (Map.Entry<String, String> entry : uuids.entrySet()) {
            if (uuid.equalsIgnoreCase(entry.getValue())) {
                return Optional.of(entry.getKey());
            }
        }
        return Optional.empty();
    }

    /**
     * The UUID filed with a held record, if the record carries one.
     *
     * @param id participant id
     * @return the player UUID, empty when none was recorded
     */
    Optional<String> uuidOf(String id) {
        return Optional.ofNullable(uuids.get(requireId(id)));
    }

    /**
     * Files the record held under {@code fromId} under {@code toId} instead, keeping its order.
     *
     * <p>Used when a renamed player reconnects: the record is keyed by the name it was captured under,
     * and the roster only knows the new name.</p>
     *
     * @param fromId the id the record is filed under now
     * @param toId the id to file it under
     * @return {@code true} when a record was moved
     * @throws IllegalArgumentException when either id is blank, or when {@code toId} already holds one
     */
    boolean rekey(String fromId, String toId) {
        String from = requireId(fromId);
        String to = requireId(toId);
        if (from.equals(to)) {
            return false;
        }
        Snapshot<P> held = snapshots.get(from);
        if (held == null || snapshots.containsKey(to)) {
            return false;
        }
        snapshots.remove(from);
        snapshots.put(to, held);
        String uuid = uuids.remove(from);
        if (uuid != null) {
            uuids.put(to, uuid);
        }
        changed();
        return true;
    }

    /**
     * Registers what to run after every change; the composition root persists the records here.
     *
     * @param listener the listener, never {@code null}
     * @throws NullPointerException when {@code listener} is {@code null}
     */
    void onChanged(Runnable listener) {
        this.onChanged = Objects.requireNonNull(listener, "listener");
    }

    /** Tells the listener that the records changed; a no-op listener by default. */
    private void changed() {
        onChanged.run();
    }

    /**
     * Whether this store still remembers the player.
     *
     * @param id participant id
     * @return {@code true} when a snapshot is held for that id
     * @throws NullPointerException when {@code id} is {@code null}
     * @throws IllegalArgumentException when {@code id} is blank
     */
    boolean contains(String id) {
        return snapshots.containsKey(requireId(id));
    }

    /**
     * Reads the snapshot without removing it.
     *
     * @param id participant id
     * @return the held snapshot, empty when the player has none
     * @throws NullPointerException when {@code id} is {@code null}
     * @throws IllegalArgumentException when {@code id} is blank
     */
    Optional<Snapshot<P>> snapshot(String id) {
        return Optional.ofNullable(snapshots.get(requireId(id)));
    }

    /**
     * Takes the snapshot out of the store; the caller is responsible for restoring it.
     *
     * <p>Removing before restoring keeps the store honest when a restore only partially succeeds: the
     * record is consumed once, so a second {@code leave} cannot re-apply an old inventory.</p>
     *
     * @param id participant id
     * @return the snapshot that was held, empty when the player has none
     * @throws NullPointerException when {@code id} is {@code null}
     * @throws IllegalArgumentException when {@code id} is blank
     */
    Optional<Snapshot<P>> remove(String id) {
        String checked = requireId(id);
        Snapshot<P> held = snapshots.remove(checked);
        if (held == null) {
            return Optional.empty();
        }
        uuids.remove(checked);
        changed();
        return Optional.of(held);
    }

    /**
     * Whether the backpack of a participant was actually emptied for the held snapshot.
     *
     * <p>{@code false} both for a participant without a snapshot and for one whose teleport never
     * happened: in either case a restore must not hand the saved items back, because the player
     * still has them.</p>
     *
     * @param id participant id
     * @return {@code true} only when a snapshot is held and its backpack was taken
     * @throws NullPointerException when {@code id} is {@code null}
     * @throws IllegalArgumentException when {@code id} is blank
     */
    boolean itemsIsolated(String id) {
        Snapshot<P> held = snapshots.get(requireId(id));
        return held != null && held.itemsIsolated();
    }

    /**
     * Marks the held snapshot as isolated once the backpack was emptied.
     *
     * @param id participant id
     * @return {@code true} when a snapshot was held and is now marked isolated, {@code false} when the
     *         participant has no snapshot or was already marked
     * @throws NullPointerException when {@code id} is {@code null}
     * @throws IllegalArgumentException when {@code id} is blank
     */
    boolean markItemsIsolated(String id) {
        String checked = requireId(id);
        Snapshot<P> held = snapshots.get(checked);
        if (held == null || held.itemsIsolated()) {
            return false;
        }
        snapshots.put(checked, held.withItemsIsolated(true));
        changed();
        return true;
    }

    /**
     * Marks the held snapshot as 'the saved items are back on the player'.
     *
     * <p>This is the completion half of {@link #markItemsIsolated}: the inventory step of a restore
     * runs once, so the flag has to flip back as soon as the stacks are on the player and before the
     * remaining steps run. A retry then sees a record whose items are closed and only finishes the
     * position and the game mode.</p>
     *
     * @param id participant id
     * @return {@code true} when a snapshot was held with its items isolated, {@code false} when the
     *         participant has no snapshot or its items were never taken
     * @throws NullPointerException when {@code id} is {@code null}
     * @throws IllegalArgumentException when {@code id} is blank
     */
    boolean markItemsRestored(String id) {
        String checked = requireId(id);
        Snapshot<P> held = snapshots.get(checked);
        if (held == null || !held.itemsIsolated()) {
            return false;
        }
        snapshots.put(checked, held.withItemsIsolated(false));
        changed();
        return true;
    }

    /**
     * Marks the held snapshot as 'the match backpack was discarded'.
     *
     * <p>D-01 wants the round's loot to stay in the round: the purge runs before the saved image comes
     * back, and the mark is what keeps a retry from discarding what the participant picked up at the
     * origin in between.</p>
     *
     * @param id participant id
     * @return {@code true} when a snapshot was held and is now marked, {@code false} when the
     *         participant has no snapshot or was already marked
     * @throws NullPointerException when {@code id} is {@code null}
     * @throws IllegalArgumentException when {@code id} is blank
     */
    boolean markItemsPurged(String id) {
        String checked = requireId(id);
        Snapshot<P> held = snapshots.get(checked);
        if (held == null || held.itemsPurged()) {
            return false;
        }
        snapshots.put(checked, held.withItemsPurged(true));
        changed();
        return true;
    }

    /**
     * Marks the held snapshot as 'the participant is already back at the origin'.
     *
     * @param id participant id
     * @return {@code true} when a snapshot was held and is now marked, {@code false} when the
     *         participant has no snapshot or was already marked
     * @throws NullPointerException when {@code id} is {@code null}
     * @throws IllegalArgumentException when {@code id} is blank
     */
    boolean markPositionRestored(String id) {
        String checked = requireId(id);
        Snapshot<P> held = snapshots.get(checked);
        if (held == null || held.positionRestored()) {
            return false;
        }
        snapshots.put(checked, held.withPositionRestored(true));
        changed();
        return true;
    }

    /**
     * Marks the held snapshot as 'the recorded game mode was already re-applied'.
     *
     * @param id participant id
     * @return {@code true} when a snapshot was held and is now marked, {@code false} when the
     *         participant has no snapshot or was already marked
     * @throws NullPointerException when {@code id} is {@code null}
     * @throws IllegalArgumentException when {@code id} is blank
     */
    boolean markGameModeRestored(String id) {
        String checked = requireId(id);
        Snapshot<P> held = snapshots.get(checked);
        if (held == null || held.gameModeRestored()) {
            return false;
        }
        snapshots.put(checked, held.withGameModeRestored(true));
        changed();
        return true;
    }

    /**
     * The phase of the held record, for {@code /pubbgame status} and the restore log lines.
     *
     * @param id participant id
     * @return the phase, empty when the participant has no snapshot
     * @throws NullPointerException when {@code id} is {@code null}
     * @throws IllegalArgumentException when {@code id} is blank
     */
    Optional<Phase> phase(String id) {
        Snapshot<P> held = snapshots.get(requireId(id));
        return held == null ? Optional.empty() : Optional.of(held.phase());
    }

    /**
     * Whether a restore of this participant was interrupted after at least one step.
     *
     * <p>Such a participant must not enter the arena again: the record no longer describes the whole
     * backpack, so emptying it would take away stacks the record will hand back a second time.</p>
     *
     * @param id participant id
     * @return {@code true} only when a snapshot is held in {@link Phase#RESTORING}
     * @throws NullPointerException when {@code id} is {@code null}
     * @throws IllegalArgumentException when {@code id} is blank
     */
    boolean restorePending(String id) {
        Snapshot<P> held = snapshots.get(requireId(id));
        return held != null && held.partiallyRestored();
    }

    /** Participant ids in capture order: a copy of the map keys. */
    List<String> ids() {
        return List.copyOf(snapshots.keySet());
    }

    /** How many players this store is holding a snapshot for. */
    int size() {
        return snapshots.size();
    }

    /** Forgets every snapshot; the next server run records fresh origins. */
    void clear() {
        snapshots.clear();
        uuids.clear();
        changed();
    }

    /**
     * Pure placement rule for one saved stack, shared by the live restore and its unit test.
     *
     * @param originalSlotEmpty whether the slot the stack came from is free again
     * @param anyEmptySlot whether the inventory still has any free slot
     * @return where the stack goes: back in its slot, anywhere, or into the world
     */
    static ItemPlacement placementFor(boolean originalSlotEmpty, boolean anyEmptySlot) {
        if (originalSlotEmpty) {
            return ItemPlacement.ORIGINAL_SLOT;
        }
        return anyEmptySlot ? ItemPlacement.OTHER_SLOT : ItemPlacement.DROP;
    }

    @Override
    public String toString() {
        return "RimsArenaSnapshotStore[size=" + size() + ", ids=" + ids() + "]";
    }

    private static String requireId(String id) {
        Objects.requireNonNull(id, "id");
        if (id.isBlank()) {
            throw new IllegalArgumentException("participant id must not be blank");
        }
        return id;
    }
}
