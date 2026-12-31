package io.github.shir0tak1na.rims.spike.rollback;

import static org.junit.jupiter.api.Assertions.*;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import org.junit.jupiter.api.Test;

class RollbackManifestTest {
    private static final RollbackRegion REGION = RollbackRegion.of(new CellKey(-2, 10, 3), 2, 2, 2);

    private static Map<CellKey, String> baselineCells() {
        Map<CellKey, String> cells = new LinkedHashMap<>();
        for (CellKey key : REGION.positions()) cells.put(key, "payload@" + key.x() + "," + key.y() + "," + key.z());
        return cells;
    }

    @Test void regionInclusiveUsesHalfOpenBoundsAndEnforcesVolumeCap() {
        RollbackRegion r = RollbackRegion.of(new CellKey(-2, 10, 3), 2, 2, 2);
        assertEquals(8, r.volume()); assertEquals(-2, r.min().x()); assertEquals(-1, r.maxX());
        assertTrue(r.contains(new CellKey(-1, 11, 4))); assertFalse(r.contains(new CellKey(0, 11, 4))); assertFalse(r.contains(new CellKey(-2, 9, 3)));
        assertEquals(REGION, RollbackRegion.inclusive(new CellKey(-2, 10, 3), new CellKey(-1, 11, 4)));
        assertThrows(IllegalArgumentException.class, () -> RollbackRegion.inclusive(new CellKey(1, 0, 0), new CellKey(0, 0, 0)));
        assertThrows(IllegalArgumentException.class, () -> RollbackRegion.of(new CellKey(0, 0, 0), 0, 1, 1));
        assertThrows(IllegalArgumentException.class, () -> RollbackRegion.of(new CellKey(0, 0, 0), 17, 16, 16));
        assertThrows(IllegalArgumentException.class, () -> RollbackRegion.of(new CellKey(Integer.MAX_VALUE, 0, 0), 2, 1, 1));
    }

    @Test void captureRequiresEveryCellInsideRegionAndRejectsOutsideOrExtra() {
        Map<CellKey, String> missing = baselineCells(); missing.remove(new CellKey(-2, 10, 3));
        assertTrue(assertThrows(IllegalArgumentException.class, () -> RollbackManifest.capture("a", REGION, missing)).getMessage().startsWith("REGION_INCOMPLETE"));
        Map<CellKey, String> extra = baselineCells(); extra.put(new CellKey(0, 0, 0), "extra");
        assertTrue(assertThrows(IllegalArgumentException.class, () -> RollbackManifest.capture("a", REGION, extra)).getMessage().startsWith("CELL_OUTSIDE_REGION"));
        Map<CellKey, String> outside = baselineCells(); outside.put(new CellKey(0, 0, 0), "outside");
        assertThrows(IllegalArgumentException.class, () -> RollbackManifest.capture("a", REGION, outside));
        for (String label : new String[] {"", " ", "bad\nlabel"}) assertThrows(IllegalArgumentException.class, () -> RollbackManifest.capture(label, REGION, baselineCells()));
        Map<CellKey, String> blankPayload = baselineCells(); blankPayload.put(new CellKey(-2, 10, 3), " ");
        assertThrows(IllegalArgumentException.class, () -> RollbackManifest.capture("a", REGION, blankPayload));
    }

    @Test void manifestIsImmutableDefensiveAndOrderIndependent() {
        Map<CellKey, String> input = baselineCells();
        RollbackManifest manifest = RollbackManifest.capture("arena-a", REGION, input);
        String digest = manifest.digest();
        input.clear(); input.put(new CellKey(-2, 10, 3), "tampered");
        assertNotEquals("tampered", manifest.baselineAt(new CellKey(-2, 10, 3))); assertEquals(digest, manifest.digest());
        assertThrows(UnsupportedOperationException.class, () -> manifest.baseline().clear());
        Map<CellKey, String> reversed = new TreeMap<>(Collections.reverseOrder()); reversed.putAll(baselineCells());
        assertEquals(digest, RollbackManifest.capture("arena-a", REGION, reversed).digest());
        assertEquals(64, digest.length()); assertTrue(digest.matches("[0-9a-f]{64}"));
    }

    @Test void digestBindsLabelCoordinatesAndPayload() {
        String base = RollbackManifest.capture("arena-a", REGION, baselineCells()).digest();
        assertNotEquals(base, RollbackManifest.capture("arena-b", REGION, baselineCells()).digest());
        Map<CellKey, String> changed = baselineCells(); changed.put(new CellKey(-2, 10, 3), "payload@changed");
        assertNotEquals(base, RollbackManifest.capture("arena-a", REGION, changed).digest());
        RollbackRegion shifted = RollbackRegion.of(new CellKey(-1, 10, 3), 2, 2, 2);
        Map<CellKey, String> shiftedCells = new LinkedHashMap<>();
        for (CellKey key : shifted.positions()) shiftedCells.put(key, "payload@" + key.x() + "," + key.y() + "," + key.z());
        assertNotEquals(base, RollbackManifest.capture("arena-a", shifted, shiftedCells).digest());
    }

    @Test void changedCellsReportsOnlyDifferencesInCoordinateOrder() {
        RollbackManifest manifest = RollbackManifest.capture("arena-a", REGION, baselineCells());
        assertTrue(manifest.matches(baselineCells())); assertTrue(manifest.changedCells(baselineCells()).isEmpty());
        Map<CellKey, String> modified = baselineCells();
        modified.put(new CellKey(-1, 11, 4), "state=changed"); modified.put(new CellKey(-2, 10, 3), "tag=changed");
        assertEquals(List.of(new CellKey(-2, 10, 3), new CellKey(-1, 11, 4)), manifest.changedCells(modified));
        Map<CellKey, String> restored = new LinkedHashMap<>(modified); restored.putAll(manifest.baseline());
        assertTrue(manifest.matches(restored), "applying baseline is idempotent");
        Map<CellKey, String> missingAfter = baselineCells(); missingAfter.remove(new CellKey(-2, 10, 3));
        assertThrows(IllegalArgumentException.class, () -> manifest.changedCells(missingAfter));
        Map<CellKey, String> extraAfter = baselineCells(); extraAfter.put(new CellKey(0, 0, 0), "extra");
        assertThrows(IllegalArgumentException.class, () -> manifest.changedCells(extraAfter));
    }

    @Test void regionPositionsAreStableSortedAndIndependent() {
        List<CellKey> first = REGION.positions();
        List<CellKey> copy = new ArrayList<>(first); Collections.reverse(copy);
        assertEquals(first, copy.stream().sorted().toList());
        assertThrows(UnsupportedOperationException.class, () -> first.add(new CellKey(0, 0, 0)));
        assertEquals(8, first.size()); assertEquals(new CellKey(-2, 10, 3), first.get(0));
    }
}
