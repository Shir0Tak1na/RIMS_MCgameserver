package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/** Locks the pure half of the arena hygiene slice: the platform geometry, without a server. */
class RimsArenaPlatformTest {
    @Test
    void thePlatformIsFifteenByFifteenCenteredOnTheSpawnOneLayerBelowTheFeet() {
        assertEquals(15, RimsArenaPlatform.SIZE);
        assertEquals(7, RimsArenaPlatform.HALF_EXTENT);
        assertEquals(0, RimsArenaPlatform.CENTER_X);
        assertEquals(0, RimsArenaPlatform.CENTER_Z);
        assertEquals(100, RimsArenaPlatform.SPAWN_Y);
        assertEquals(99, RimsArenaPlatform.Y);
        assertEquals((int) RimsArenaPlacement.ARENA_SPAWN.y() - 1, RimsArenaPlatform.Y,
                "the platform is the block directly under the spawn feet");
    }

    @Test
    void cellsEnumerateAllTwoHundredTwentyFiveBlocksOfTheOneLayer() {
        List<RimsArenaPlatform.Cell> cells = RimsArenaPlatform.cells();
        assertEquals(225, cells.size());
        assertEquals(225, new HashSet<>(cells).size(), "every cell is enumerated exactly once");
        for (RimsArenaPlatform.Cell cell : cells) {
            assertEquals(99, cell.y(), "the platform is one layer, never a box");
            assertTrue(Math.abs(cell.x()) <= 7, "x outside the 15 wide platform: " + cell);
            assertTrue(Math.abs(cell.z()) <= 7, "z outside the 15 deep platform: " + cell);
            assertTrue(RimsArenaPlatform.contains(cell.x(), cell.y(), cell.z()));
        }
    }

    @Test
    void cellsCoverEveryColumnOfTheSquareExactlyOnce() {
        Set<String> columns = new HashSet<>();
        for (RimsArenaPlatform.Cell cell : RimsArenaPlatform.cells()) {
            columns.add(cell.x() + "," + cell.z());
        }
        assertEquals(225, columns.size());
        for (int x = -7; x <= 7; x++) {
            for (int z = -7; z <= 7; z++) {
                assertTrue(columns.contains(x + "," + z), "missing column " + x + "," + z);
            }
        }
    }

    @Test
    void containsStopsAtTheEdgeAndOnlyOnThePlatformLayer() {
        assertTrue(RimsArenaPlatform.contains(0, 99, 0));
        assertTrue(RimsArenaPlatform.contains(7, 99, 7));
        assertTrue(RimsArenaPlatform.contains(-7, 99, -7));
        assertFalse(RimsArenaPlatform.contains(8, 99, 0), "one block east of the edge is outside");
        assertFalse(RimsArenaPlatform.contains(0, 99, 8), "one block south of the edge is outside");
        assertFalse(RimsArenaPlatform.contains(0, 100, 0), "the spawn feet layer is not platform");
        assertFalse(RimsArenaPlatform.contains(0, 98, 0), "the layer below is not platform");
    }

    @Test
    void theCellListIsAnImmutableSnapshot() {
        List<RimsArenaPlatform.Cell> cells = RimsArenaPlatform.cells();
        assertThrows(UnsupportedOperationException.class,
                () -> cells.add(new RimsArenaPlatform.Cell(0, 99, 0)));
        assertThrows(UnsupportedOperationException.class, () -> cells.remove(0));
        assertEquals(225, RimsArenaPlatform.cells().size());
    }
}
