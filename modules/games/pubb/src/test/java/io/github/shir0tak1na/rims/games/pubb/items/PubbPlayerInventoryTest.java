package io.github.shir0tak1na.rims.games.pubb.items;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import org.junit.jupiter.api.Test;

class PubbPlayerInventoryTest {
    @Test void exposesTheLegacySlotDomains() {
        assertEquals(41, PubbPlayerInventory.TOTAL_SLOTS);
        assertEquals(40, PubbPlayerInventory.ARMORY_SLOTS);
        assertEquals(40, PubbPlayerInventory.OFFHAND_SLOT);
        assertEquals(36, PubbPlayerInventory.STORAGE_SLOTS);
    }

    @Test void requiresFortyOneSlotsAndCopiesInput() {
        assertThrows(IllegalArgumentException.class, () -> PubbPlayerInventory.of(new ArrayList<>()));
        assertThrows(NullPointerException.class, () -> PubbPlayerInventory.of(null));
        List<PubbInventory.Stack> slots = new ArrayList<>(Collections.nCopies(41, null));
        PubbPlayerInventory inventory = PubbPlayerInventory.of(slots);
        slots.set(0, new PubbInventory.Stack("minecraft:stone", 1, ""));
        assertTrue(inventory.isEmpty(0));
    }

    @Test void withSlotAndClearReturnNewInstances() {
        PubbPlayerInventory empty = PubbPlayerInventory.empty();
        PubbPlayerInventory filled = empty.withSlot(40, new PubbInventory.Stack("minecraft:shield", 1, ""));
        assertTrue(empty.isEmpty(40));
        assertEquals("minecraft:shield", filled.slot(40).itemId());
        assertTrue(filled.clear(40).isEmpty(40));
        assertThrows(IndexOutOfBoundsException.class, () -> empty.withSlot(41, null));
    }
}