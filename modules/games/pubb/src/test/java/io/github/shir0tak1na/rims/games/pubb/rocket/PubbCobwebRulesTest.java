package io.github.shir0tak1na.rims.games.pubb.rocket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Random;
import java.util.Set;
import org.junit.jupiter.api.Test;

/**
 * Locks the cobweb sphere, the protection list and the thirty percent roll.
 */
class PubbCobwebRulesTest {
    @Test
    void theSphereHasTheLegacyLayers() {
        List<PubbCobwebRules.Offset> offsets = PubbCobwebRules.offsets();
        assertEquals(257, offsets.size(), "a sphere of radius four has 265 offsets");
        assertEquals(new HashSet<>(offsets).size(), offsets.size(), "no duplicates");

        int atZero = 0;
        int atFour = 0;
        for (PubbCobwebRules.Offset offset : offsets) {
            assertTrue(offset.dx() * offset.dx() + offset.dy() * offset.dy() + offset.dz() * offset.dz()
                    <= PubbCobwebRules.RADIUS * PubbCobwebRules.RADIUS);
            if (offset.dy() == 0) {
                atZero++;
            }
            if (offset.dy() == 4 || offset.dy() == -4) {
                atFour++;
            }
        }
        assertEquals(49, atZero, "the equator is a 7x7 disc");
        assertEquals(2, atFour, "the poles are one offset each");
    }

    @Test
    void theProtectionListMatchesTheLegacyTag() {
        assertTrue(PubbCobwebRules.protectedBlock("minecraft:chest"));
        assertTrue(PubbCobwebRules.protectedBlock("minecraft:bedrock"));
        assertTrue(PubbCobwebRules.protectedBlock("minecraft:spawner"));
        assertFalse(PubbCobwebRules.protectedBlock("minecraft:stone"));
        assertFalse(PubbCobwebRules.protectedBlock("minecraft:air"));
    }

    @Test
    void theRollIsRoughlyThirtyPercent() {
        Random random = new Random(3L);
        int total = 0;
        int chosen = 0;
        for (int index = 0; index < 200; index++) {
            chosen += PubbCobwebRules.roll(random).size();
            total += PubbCobwebRules.offsets().size();
        }
        double ratio = chosen / (double) total;
        assertTrue(Math.abs(ratio - 0.30D) < 0.03D, "ratio " + ratio);
    }

    @Test
    void badInputIsRejected() {
        assertThrows(NullPointerException.class, () -> PubbCobwebRules.roll(null));
        Set<PubbCobwebRules.Offset> offsets = new HashSet<>(PubbCobwebRules.offsets());
        assertTrue(offsets.contains(new PubbCobwebRules.Offset(0, 0, 0)));
    }
}
