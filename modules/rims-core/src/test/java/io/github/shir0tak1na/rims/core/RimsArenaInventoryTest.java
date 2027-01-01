package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Locks the 41 slot round trip of one participant: record all 41, empty all 41, hand all 41 back.
 *
 * <p>A live round observed a participant who joined the arena with four armour slots still
 * occupied: the isolation step stopped where the storage slots end, so slots {@code 36..40} - the
 * four armour pieces and the off-hand - were never taken away even though the snapshot had always
 * recorded them. These tests pin the slot model itself, so a clear that stops at slot 35, or a
 * restore that fails to put a chest plate back on the body, fails here without a server.</p>
 */
class RimsArenaInventoryTest {

    /** A 41 slot inventory over plain strings; {@code ""} is the empty stack. */
    private static final class FakeInventory implements RimsArenaInventory.Slots<String> {
        private final String[] slots = new String[RimsArenaInventory.TOTAL_SLOTS];

        FakeInventory() {
            Arrays.fill(slots, "");
        }

        FakeInventory with(int slot, String stack) {
            slots[slot] = stack;
            return this;
        }

        FakeInventory filledWith(String pattern) {
            for (int slot = 0; slot < slots.length; slot++) {
                slots[slot] = pattern + slot;
            }
            return this;
        }

        String at(int slot) {
            return slots[slot];
        }

        @Override
        public String get(int slot) {
            return slots[slot];
        }

        @Override
        public String copy(int slot) {
            // A String is immutable, so it is already detached from the live slot.
            return slots[slot];
        }

        @Override
        public void set(int slot, String value) {
            slots[slot] = value;
        }

        @Override
        public boolean isEmpty(String value) {
            return value.isEmpty();
        }

        @Override
        public String empty() {
            return "";
        }

        @Override
        public boolean addElsewhere(String value) {
            for (int slot = 0; slot < slots.length; slot++) {
                if (slots[slot].isEmpty()) {
                    slots[slot] = value;
                    return true;
                }
            }
            return false;
        }
    }

    /** A glove, a chest plate and a shield: the three slots a join used to leave on the body. */
    private static FakeInventory dressedParticipant() {
        return new FakeInventory()
                .with(0, "sword")
                .with(36, "boots")
                .with(37, "leggings")
                .with(38, "chestplate")
                .with(39, "helmet")
                .with(40, "shield");
    }

    /** The slot model itself: 36 storage, then armour 36..39, then the off-hand at 40. */
    @Test
    void theImageIsThirtySixStorageFourArmourAndOneOffHand() {
        assertEquals(41, RimsArenaInventory.TOTAL_SLOTS);
        assertEquals(36, RimsArenaInventory.FIRST_ARMOR_SLOT);
        assertEquals(40, RimsArenaInventory.OFFHAND_SLOT);
        assertEquals(RimsArenaSnapshotStore.TOTAL_SLOTS, RimsArenaInventory.TOTAL_SLOTS);
    }

    /** The snapshot has always held the armour and the off-hand, not only the storage slots. */
    @Test
    void theSnapshotHoldsAllFortyOneSlots() {
        FakeInventory inventory = dressedParticipant();

        String[] image = RimsArenaInventory.capture(inventory, String[]::new);

        assertEquals(41, image.length);
        assertEquals("sword", image[0]);
        assertEquals("boots", image[36]);
        assertEquals("leggings", image[37]);
        assertEquals("chestplate", image[38]);
        assertEquals("helmet", image[39]);
        assertEquals("shield", image[40]);
    }

    /** The isolation the round runs after the teleport empties every recorded slot, armour included. */
    @Test
    void theIsolationEmptiesAllFortyOneSlots() {
        FakeInventory inventory = new FakeInventory().filledWith("stack-");

        int cleared = RimsArenaInventory.clear(inventory);

        assertEquals(41, cleared);
        for (int slot = 0; slot < RimsArenaInventory.TOTAL_SLOTS; slot++) {
            assertTrue(inventory.at(slot).isEmpty(),
                    "slot " + slot + " still holds " + inventory.at(slot));
        }
        // The four slots the live round reported as still occupied after a join.
        assertTrue(inventory.at(36).isEmpty(), "boots slot 36");
        assertTrue(inventory.at(37).isEmpty(), "leggings slot 37");
        assertTrue(inventory.at(38).isEmpty(), "chestplate slot 38");
        assertTrue(inventory.at(39).isEmpty(), "helmet slot 39");
        assertTrue(inventory.at(40).isEmpty(), "off-hand slot 40");
    }

    /** The round trip: what the isolation took away comes back to the slot it was taken from. */
    @Test
    void theRestorePutsArmourAndOffHandBackIntoTheirOwnSlots() {
        FakeInventory inventory = dressedParticipant();
        String[] image = RimsArenaInventory.capture(inventory, String[]::new);
        RimsArenaInventory.clear(inventory);
        List<String> dropped = new ArrayList<>();

        RimsArenaInventory.Restored restored =
                RimsArenaInventory.restore(inventory, image, dropped::add);

        assertEquals("sword", inventory.at(0));
        assertEquals("boots", inventory.at(36));
        assertEquals("leggings", inventory.at(37));
        assertEquals("chestplate", inventory.at(38));
        assertEquals("helmet", inventory.at(39));
        assertEquals("shield", inventory.at(40));
        assertEquals(new RimsArenaInventory.Restored(6, 0, 0), restored);
        assertTrue(restored.complete());
        assertEquals(6, restored.total());
        assertEquals(List.of(), dropped);
    }

    /**
     * Loot in the armour slot is never overwritten: the saved piece moves to a free slot instead.
     *
     * <p>Since D-01 the restore orchestration purges the match backpack before this step, so the
     * ordinary restore finds an empty inventory and every stack returns to its own slot. This path
     * stays tested because it is the fallback for a record whose purge was skipped, and the rule it
     * pins is the one that matters either way: nothing the round left behind may be overwritten.</p>
     */
    @Test
    void aSavedPieceMovesWhenTheRoundFilledTheArmourSlot() {
        FakeInventory inventory = new FakeInventory().with(38, "chestplate");
        String[] image = RimsArenaInventory.capture(inventory, String[]::new);
        RimsArenaInventory.clear(inventory);
        inventory.with(38, "loot");
        List<String> dropped = new ArrayList<>();

        RimsArenaInventory.Restored restored =
                RimsArenaInventory.restore(inventory, image, dropped::add);

        assertEquals("loot", inventory.at(38),
                "without a purge the round loot keeps its slot; the caller clears it first (D-01)");
        assertTrue(anySlotHolds(inventory, "chestplate"), "the saved chest plate was dropped");
        assertEquals(0, restored.ownSlot());
        assertEquals(1, restored.otherSlot());
        assertEquals(0, restored.dropped());
    }

    /** A full inventory is not allowed to delete gear: the stack is dropped and reported. */
    @Test
    void aSavedStackIsDroppedWhenNothingFits() {
        FakeInventory inventory = new FakeInventory().with(40, "shield");
        String[] image = RimsArenaInventory.capture(inventory, String[]::new);
        RimsArenaInventory.clear(inventory);
        inventory.filledWith("loot-");
        List<String> dropped = new ArrayList<>();

        RimsArenaInventory.Restored restored =
                RimsArenaInventory.restore(inventory, image, dropped::add);

        assertEquals(List.of("shield"), dropped);
        assertEquals(1, restored.dropped());
        assertFalse(restored.complete());
    }

    /** An image of the wrong length is a programming error, not a short inventory. */
    @Test
    void anImageOfTheWrongLengthIsRejected() {
        FakeInventory inventory = new FakeInventory();

        assertThrows(IllegalArgumentException.class,
                () -> RimsArenaInventory.capture(inventory, size -> new String[size - 1]));
    }

    private static boolean anySlotHolds(FakeInventory inventory, String stack) {
        for (int slot = 0; slot < RimsArenaInventory.TOTAL_SLOTS; slot++) {
            if (stack.equals(inventory.at(slot))) {
                return true;
            }
        }
        return false;
    }
}
