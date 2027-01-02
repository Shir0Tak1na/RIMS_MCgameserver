package io.github.shir0tak1na.rims.games.pubb.map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Locks the indoor point tables transcribed from the legacy indoor functions.
 */
class PubbIndoorPointsTest {
    @Test
    void theEightModulesCarryFortyFivePoints() {
        assertEquals(8, PubbIndoorPoints.moduleCount());
        assertEquals(45, PubbIndoorPoints.totalPoints());
        for (String module : List.of("endfield", "iceground", "jungle", "kindom", "mountain",
                "pond", "sand", "snowdin")) {
            assertFalse(PubbIndoorPoints.forModule(module).isEmpty(), module);
        }
        assertEquals(7, PubbIndoorPoints.forModule("endfield").size());
        assertEquals(8, PubbIndoorPoints.forModule("jungle").size());
        assertEquals(5, PubbIndoorPoints.forModule("pond").size());
        assertEquals(new PubbIndoorPoints.Point(26, 10, 24), PubbIndoorPoints.forModule("endfield").get(0));
        assertEquals(new PubbIndoorPoints.Point(42, 10, 23), PubbIndoorPoints.forModule("pond").get(0));
    }

    @Test
    void aModuleWithoutPointsAnswersEmpty() {
        assertEquals(List.of(), PubbIndoorPoints.forModule("ocean"));
        assertEquals(List.of(), PubbIndoorPoints.forFunction("pubb:mapgen/indoor/unknown"));
        assertEquals(List.of(), PubbIndoorPoints.forFunction("no-slash"));
    }

    /** The legacy indoor functions are addressable by their function id, not only by module id. */
    @Test
    void aFunctionIdResolvesToItsModule() {
        assertEquals(PubbIndoorPoints.forModule("jungle"),
                PubbIndoorPoints.forFunction("pubb:mapgen/indoor/jungle"));
        assertEquals(Set.of(), Set.copyOf(PubbIndoorPoints.forModule("volcano")));
    }

    @Test
    void everyPointStaysInsideItsModule() {
        for (String module : List.of("endfield", "iceground", "jungle", "kindom", "mountain",
                "pond", "sand", "snowdin")) {
            for (PubbIndoorPoints.Point point : PubbIndoorPoints.forModule(module)) {
                assertTrue(point.dx() >= 0 && point.dx() < PubbIndoorPoints.MODULE_EDGE, module);
                assertTrue(point.dz() >= 0 && point.dz() < PubbIndoorPoints.MODULE_EDGE, module);
                assertTrue(point.dy() >= 0, module);
            }
        }
    }

    @Test
    void badInputIsRejected() {
        assertThrows(NullPointerException.class, () -> PubbIndoorPoints.forModule(null));
        assertThrows(NullPointerException.class, () -> PubbIndoorPoints.forFunction(null));
        assertThrows(IllegalArgumentException.class, () -> new PubbIndoorPoints.Point(48, 0, 0));
        assertThrows(IllegalArgumentException.class, () -> new PubbIndoorPoints.Point(0, 0, -1));
        assertThrows(IllegalArgumentException.class, () -> new PubbIndoorPoints.Point(0, -1, 0));
    }
}
