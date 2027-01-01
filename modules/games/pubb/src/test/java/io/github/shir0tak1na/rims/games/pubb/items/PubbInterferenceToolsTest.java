package io.github.shir0tak1na.rims.games.pubb.items;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import org.junit.jupiter.api.Test;
import io.github.shir0tak1na.rims.games.pubb.items.PubbInventory.Stack;

class PubbInterferenceToolsTest {
    static List<Stack> sample() {
        List<Stack> slots = new ArrayList<>(Collections.nCopies(36, null));
        for (int i = 0; i < 36; i++) slots.set(i, new Stack("minecraft:item_" + i, i + 1, "{slot:" + i + "}"));
        return slots;
    }

    @Test void pollutionPaneIsLegacyLightGrayNonStackable() {
        assertEquals("minecraft:light_gray_stained_glass_pane", PubbInterferenceTools.POLLUTION_PANE);
        assertEquals(1, PubbInterferenceTools.POLLUTION_PANE_MAX_STACK_SIZE);
        PubbInventory.InsertOutcome ok = PubbInterferenceTools.pollute(PubbInventory.empty());
        assertFalse(ok.dropped());
        assertEquals(0, ok.placedSlot());
        assertEquals(PubbInterferenceTools.POLLUTION_PANE, ok.inventory().slot(0).itemId());
        List<Stack> full = new ArrayList<>(Collections.nCopies(36, new Stack("minecraft:stone", 1, "")));
        PubbInventory.InsertOutcome drop = PubbInterferenceTools.pollute(PubbInventory.of(full));
        assertTrue(drop.dropped());
        assertEquals(-1, drop.placedSlot());
    }

    @Test void swapPairAlwaysPicksTwoDifferentSlotsInsideRange() {
        int[] pair = PubbInterferenceTools.swapPair(new Random(7), 36);
        assertTrue(pair[0] >= 0 && pair[0] < 36);
        assertTrue(pair[1] >= 0 && pair[1] < 36);
        assertNotEquals(pair[0], pair[1]);
        assertThrows(IllegalArgumentException.class, () -> PubbInterferenceTools.swapPair(new Random(1), 1));
    }

    @Test void tidyMasterRunsTwelveSingleSwapRoundsAndKeepsEveryStack() {
        PubbInventory before = PubbInventory.of(sample());
        PubbInventory after = PubbInterferenceTools.tidyMaster(before, new Random(20261231));
        int[] beforeCounts = new int[36];
        int[] afterCounts = new int[36];
        for (int i = 0; i < 36; i++) { beforeCounts[before.slot(i).count() - 1]++; afterCounts[after.slot(i).count() - 1]++; }
        assertArrayEquals(beforeCounts, afterCounts);
        for (int i = 0; i < 36; i++) assertNotNull(after.slot(i));
        assertEquals(12, PubbInterferenceTools.TIDY_SWAP_ROUNDS);
    }

    @Test void tidyMasterKeepsEmptySlotsAndNeverInventsStacks() {
        List<Stack> slots = new ArrayList<>(Collections.nCopies(36, null));
        slots.set(3, new Stack("minecraft:diamond", 2, "{x:1}"));
        slots.set(35, new Stack("minecraft:apple", 5, ""));
        PubbInventory after = PubbInterferenceTools.tidyMaster(PubbInventory.of(slots), new Random(7));
        int occupied = 0;
        for (int i = 0; i < 36; i++) if (!after.isEmpty(i)) occupied++;
        assertEquals(2, occupied);
        assertTrue(java.util.stream.IntStream.range(0, 36).mapToObj(after::slot)
                .filter(java.util.Objects::nonNull)
                .anyMatch(stack -> stack.equals(new Stack("minecraft:diamond", 2, "{x:1}"))));
    }

    @Test void qilinMembershipAndCircularArmoryCursorSkipTheOffhand() {
        assertTrue(PubbInterferenceTools.isQilinDisarmable("minecraft:iron_sword"));
        assertTrue(PubbInterferenceTools.isQilinDisarmable("minecraft:netherite_boots"));
        assertFalse(PubbInterferenceTools.isQilinDisarmable("minecraft:apple"));
        assertFalse(PubbInterferenceTools.isQilinDisarmable(null));
        List<Stack> slots = new ArrayList<>(Collections.nCopies(PubbPlayerInventory.TOTAL_SLOTS, null));
        slots.set(39, new Stack("minecraft:diamond_helmet", 1, ""));
        slots.set(PubbPlayerInventory.OFFHAND_SLOT, new Stack("minecraft:shield", 1, ""));
        PubbPlayerInventory inventory = PubbPlayerInventory.of(slots);
        assertEquals(39, PubbInterferenceTools.firstDisarmableSlot(inventory, 30));
        assertEquals(39, PubbInterferenceTools.firstDisarmableSlot(inventory, 0));
        List<Stack> offhandOnly = new ArrayList<>(Collections.nCopies(PubbPlayerInventory.TOTAL_SLOTS, null));
        offhandOnly.set(PubbPlayerInventory.OFFHAND_SLOT, new Stack("minecraft:shield", 1, ""));
        assertEquals(-1, PubbInterferenceTools.firstDisarmableSlot(PubbPlayerInventory.of(offhandOnly), 0));
    }
}
