package io.github.shir0tak1na.rims.core;

import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.IntFunction;

/**
 * The inventory image of one participant: capture all 41 slots, empty all 41, put all 41 back.
 *
 * <h2>Why this exists as its own class</h2>
 * <p>A live round reported a participant who entered the arena with their armour still on: the
 * isolation step of {@link RimsArenaEntry} emptied the storage slots and the hotbar and never
 * touched armour slots {@code 36..39} or the off-hand slot {@code 40}. The record was not the
 * problem - the snapshot always covered {@code 36 + 4 + 1} slots - so the round trip was
 * asymmetric: something that was recorded was never taken away, and something that was taken away
 * would never have been handed back.</p>
 *
 * <p>The cause was a slot count that did not mean what it looked like. The vanilla
 * {@code Inventory#getContainerSize()} answers {@code 36} storage slots plus every equipment slot
 * the server version happens to map - seven of them - so a loop over that number both misses the
 * declared 41-slot model whenever the mapping shrinks and reaches two slots ({@code 41 body},
 * {@code 42 saddle}) the snapshot never held. A slot that is emptied without a record is an item
 * that cannot come back, so the count is taken from {@link RimsArenaSnapshotStore#TOTAL_SLOTS}
 * here, once, and every step of the round trip walks exactly those slots.</p>
 *
 * <h2>Three steps, one slot model</h2>
 * <ul>
 *   <li>{@link #capture} copies every one of the 41 slots before the teleport, detached from the
 *       live stacks;</li>
 *   <li>{@link #clear} writes the empty value into every one of the 41 slots - storage, armour and
 *       off-hand - and never into a slot outside the model;</li>
 *   <li>{@link #restore} walks the same 41 slots and puts each saved stack back where it came
 *       from: its own slot when that slot is free, any other free slot when the round filled it,
 *       and into the world when nothing fits.</li>
 * </ul>
 *
 * <p>Pure Java: no Minecraft type is imported. {@link Slots} is the one view a caller has to
 * provide, so a plain JUnit test can run the whole round trip over a {@code String[]} and pin the
 * slot numbers a live server reported wrong.</p>
 *
 */
final class RimsArenaInventory {

    /** The slots this image covers: {@code 36} storage + {@code 4} armour + {@code 1} off-hand. */
    static final int TOTAL_SLOTS = RimsArenaSnapshotStore.TOTAL_SLOTS;

    /** The first armour slot; the four armour slots run {@code 36..39}. */
    static final int FIRST_ARMOR_SLOT = RimsArenaSnapshotStore.STORAGE_SLOTS;

    /** The one off-hand slot, right after the armour. */
    static final int OFFHAND_SLOT = FIRST_ARMOR_SLOT + RimsArenaSnapshotStore.ARMOR_SLOTS;

    /**
     * One live inventory, addressed by the same slot numbers the image uses.
     *
     * <p>{@code 0..35} are the storage slots and the hotbar, {@code 36..39} boots, leggings, chest
     * plate and helmet, {@code 40} the off-hand. A caller must accept every index of
     * {@link #TOTAL_SLOTS}; an inventory that refuses one of them cannot be isolated safely.</p>
     *
     * @param <T> the stack type
     */
    interface Slots<T> {
        /** The value in {@code slot}, never {@code null}. */
        T get(int slot);

        /** The value in {@code slot}, detached so a later write cannot change it. */
        T copy(int slot);

        /** Writes {@code value} into {@code slot}. */
        void set(int slot, T value);

        /** Whether {@code value} counts as nothing in this inventory. */
        boolean isEmpty(T value);

        /** The nothing value of this inventory. */
        T empty();

        /** Puts one stack anywhere the inventory still has room; {@code false} when it has none. */
        boolean addElsewhere(T value);
    }

    /**
     * Where the 41 saved stacks went when the image was put back.
     *
     * @param ownSlot stacks that returned to the slot they were taken from
     * @param otherSlot stacks that had to move to another free slot
     * @param dropped stacks the inventory could not hold and that went into the world
     */
    record Restored(int ownSlot, int otherSlot, int dropped) {
        Restored {
            if (ownSlot < 0 || otherSlot < 0 || dropped < 0) {
                throw new IllegalArgumentException("a restore count cannot be negative");
            }
        }

        /** How many saved stacks the image held. */
        int total() {
            return ownSlot + otherSlot + dropped;
        }

        /** Whether every saved stack fitted: nothing was lost. */
        boolean complete() {
            return dropped == 0;
        }

        /** {@code ownSlot=.. otherSlot=.. dropped=..}. */
        String describe() {
            return "ownSlot=" + ownSlot + " otherSlot=" + otherSlot + " dropped=" + dropped;
        }
    }

    private RimsArenaInventory() {
    }

    /**
     * Copies all {@link #TOTAL_SLOTS} slots of {@code slots}, armour and off-hand included.
     *
     * @param slots the live inventory to record
     * @param factory a factory for the image array, e.g. {@code ItemStack[]::new}
     * @param <T> the stack type
     * @return a new image of exactly {@link #TOTAL_SLOTS} slots, never {@code null}
     * @throws NullPointerException when an argument is {@code null} or a slot copies to {@code null}
     * @throws IllegalArgumentException when {@code factory} returns an array of the wrong length
     */
    static <T> T[] capture(Slots<T> slots, IntFunction<T[]> factory) {
        Objects.requireNonNull(slots, "slots");
        Objects.requireNonNull(factory, "factory");
        T[] image = factory.apply(TOTAL_SLOTS);
        if (image.length != TOTAL_SLOTS) {
            throw new IllegalArgumentException(
                    "an inventory image has " + TOTAL_SLOTS + " slots, not " + image.length);
        }
        for (int slot = 0; slot < TOTAL_SLOTS; slot++) {
            image[slot] = Objects.requireNonNull(slots.copy(slot),
                    "slot " + slot + " copied to null");
        }
        return image;
    }

    /**
     * Empties all {@link #TOTAL_SLOTS} slots of {@code slots}, armour and off-hand included.
     *
     * <p>Called only when the snapshot is held: emptying a slot the record does not carry would
     * take that item away for good.</p>
     *
     * @param slots the live inventory to empty
     * @param <T> the stack type
     * @return the number of slots that were emptied, always {@link #TOTAL_SLOTS}
     * @throws NullPointerException when an argument is {@code null}, or when the inventory has no
     *         empty value to write
     */
    static <T> int clear(Slots<T> slots) {
        Objects.requireNonNull(slots, "slots");
        T empty = Objects.requireNonNull(slots.empty(), "empty");
        for (int slot = 0; slot < TOTAL_SLOTS; slot++) {
            slots.set(slot, empty);
        }
        return TOTAL_SLOTS;
    }

    /**
     * Puts one saved image back, slot by slot, in the order the slots were recorded.
     *
     * <p>The decision per slot is {@link RimsArenaSnapshotStore#placementFor}: the saved stack
     * returns to its own slot when that slot is free again - the ordinary case, and the one that
     * puts armour back on the body - moves to any free slot when the participant filled it up
     * during the round, and is handed to {@code drop} instead of being deleted when nothing
     * fits.</p>
     *
     * @param slots the live inventory to restore into
     * @param image the saved image, normally {@link #TOTAL_SLOTS} slots
     * @param drop what to do with a stack that no longer fits, never {@code null}
     * @param <T> the stack type
     * @return where the stacks went, never {@code null}
     * @throws NullPointerException when {@code slots} or {@code drop} is {@code null}
     */
    static <T> Restored restore(Slots<T> slots, T[] image, Consumer<T> drop) {
        Objects.requireNonNull(slots, "slots");
        Objects.requireNonNull(image, "image");
        Objects.requireNonNull(drop, "drop");
        int ownSlot = 0;
        int otherSlot = 0;
        int dropped = 0;
        for (int slot = 0; slot < image.length; slot++) {
            T stack = image[slot];
            if (stack == null || slots.isEmpty(stack)) {
                continue;
            }
            boolean ownSlotFree = slot < TOTAL_SLOTS && slots.isEmpty(slots.get(slot));
            RimsArenaSnapshotStore.ItemPlacement placement =
                    RimsArenaSnapshotStore.placementFor(ownSlotFree, hasFreeSlot(slots));
            if (placement == RimsArenaSnapshotStore.ItemPlacement.ORIGINAL_SLOT) {
                slots.set(slot, stack);
                ownSlot++;
                continue;
            }
            if (placement == RimsArenaSnapshotStore.ItemPlacement.OTHER_SLOT
                    && slots.addElsewhere(stack)) {
                otherSlot++;
                continue;
            }
            drop.accept(stack);
            dropped++;
        }
        return new Restored(ownSlot, otherSlot, dropped);
    }

    /** Whether any of the {@link #TOTAL_SLOTS} slots is free, armour and off-hand included. */
    private static <T> boolean hasFreeSlot(Slots<T> slots) {
        for (int slot = 0; slot < TOTAL_SLOTS; slot++) {
            if (slots.isEmpty(slots.get(slot))) {
                return true;
            }
        }
        return false;
    }
}
