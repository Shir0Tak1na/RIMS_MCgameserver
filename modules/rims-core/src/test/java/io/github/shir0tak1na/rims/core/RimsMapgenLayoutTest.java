package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Pins the {@code mapgen v0} layout: the four quadrant offsets and the one placement height.
 *
 * <p>A wrong offset silently moves a colour marker into another quadrant - the arena still looks
 * built but the round is laid out wrong - so the numbers are locked here instead of being repeated
 * in the command or in a manual check. No Minecraft class is touched.</p>
 */
class RimsMapgenLayoutTest {
    @Test
    void thePlacementHeightIsTheTopWaterLayerOfTheFrozenPreset() {
        // The frozen arena preset is one bedrock layer at min_y=-64 plus 128 water layers, so the
        // topmost water block - the only surface mapgen v0 can stand on - is y=64.
        assertEquals(64, RimsMapgenLayout.PLACEMENT_Y);
        assertEquals(16, RimsMapgenLayout.AXIS_OFFSET);
    }

    @Test
    void theFourSlotsSitOnTheTwoAxesSixteenBlocksFromTheOrigin() {
        assertEquals(new RimsMapgenLayout.Slot("blue", -16, 64, -16), RimsMapgenLayout.BLUE);
        assertEquals(new RimsMapgenLayout.Slot("green", 16, 64, -16), RimsMapgenLayout.GREEN);
        assertEquals(new RimsMapgenLayout.Slot("red", -16, 64, 16), RimsMapgenLayout.RED);
        assertEquals(new RimsMapgenLayout.Slot("yellow", 16, 64, 16), RimsMapgenLayout.YELLOW);
    }

    @Test
    void thePlacementOrderIsNorthWestNorthEastSouthWestSouthEast() {
        assertEquals(List.of("blue", "green", "red", "yellow"),
                RimsMapgenLayout.slots().stream().map(RimsMapgenLayout.Slot::color).toList());
        assertEquals(List.of(-16, 16, -16, 16),
                RimsMapgenLayout.slots().stream().map(RimsMapgenLayout.Slot::x).toList());
        assertEquals(List.of(-16, -16, 16, 16),
                RimsMapgenLayout.slots().stream().map(RimsMapgenLayout.Slot::z).toList());
    }

    @Test
    void everySlotUsesTheSameHeightAndOneCornerOfTheQuadrant() {
        for (RimsMapgenLayout.Slot slot : RimsMapgenLayout.slots()) {
            assertEquals(RimsMapgenLayout.PLACEMENT_Y, slot.y(), slot::describe);
            assertEquals(RimsMapgenLayout.AXIS_OFFSET, Math.abs(slot.x()), slot::describe);
            assertEquals(RimsMapgenLayout.AXIS_OFFSET, Math.abs(slot.z()), slot::describe);
        }
    }

    @Test
    void everySlotResolvesToTheRimsStructureNamespace() {
        Set<String> ids = new HashSet<>();
        for (RimsMapgenLayout.Slot slot : RimsMapgenLayout.slots()) {
            assertEquals("rims:" + slot.color(), slot.templateId());
            assertTrue(slot.templateId().startsWith(RimsMapgenLayout.TEMPLATE_NAMESPACE + ":"),
                    slot::templateId);
            ids.add(slot.templateId());
        }
        assertEquals(RimsMapgenLayout.slots().size(), ids.size());
    }

    @Test
    void theSlotListIsAnImmutableSnapshotAndColorsMustNotBeBlank() {
        assertEquals(4, RimsMapgenLayout.slots().size());
        assertThrows(UnsupportedOperationException.class,
                () -> RimsMapgenLayout.slots().add(RimsMapgenLayout.BLUE));
        assertThrows(IllegalArgumentException.class,
                () -> new RimsMapgenLayout.Slot("  ", 0, 64, 0));
        assertThrows(IllegalArgumentException.class,
                () -> new RimsMapgenLayout.Slot(null, 0, 64, 0));
    }
}
