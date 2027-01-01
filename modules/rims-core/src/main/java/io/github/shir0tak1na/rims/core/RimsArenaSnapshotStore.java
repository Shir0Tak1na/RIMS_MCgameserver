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
     * @param <P> payload type
     */
    record Snapshot<P>(String dimensionId, double x, double y, double z, float yaw, float pitch,
            String gameMode, P payload, boolean itemsIsolated) {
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
         * A snapshot whose backpack was taken, the ordinary case.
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
            this(dimensionId, x, y, z, yaw, pitch, gameMode, payload, true);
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
            return new Snapshot<>(dimensionId, x, y, z, yaw, pitch, gameMode, payload, isolated);
        }

        /** {@code dimension at x, y, z yaw=.. pitch=.. mode=..}, the shape every restore log line uses. */
        String describe() {
            return dimensionId + " at " + x + ", " + y + ", " + z
                    + " yaw=" + yaw + " pitch=" + pitch + " mode=" + gameMode;
        }
    }

    /** Snapshots by participant id, in capture order; a player has at most one live origin. */
    private final Map<String, Snapshot<P>> snapshots = new LinkedHashMap<>();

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
        String checked = requireId(id);
        Objects.requireNonNull(snapshot, "snapshot");
        if (snapshots.containsKey(checked)) {
            return false;
        }
        snapshots.put(checked, snapshot);
        return true;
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
        return Optional.ofNullable(snapshots.remove(requireId(id)));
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
        return true;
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
