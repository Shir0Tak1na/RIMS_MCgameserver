package io.github.shir0tak1na.rims.games.pubb.zone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.EnumMap;
import java.util.Map;
import java.util.Random;
import org.junit.jupiter.api.Test;

/**
 * Locks the final-phase airdrop: the whole-map range, the eight-entry weights and the interval decay.
 */
class PubbFinalDropsTest {
    @Test
    void theRollMatchesTheLegacyWeights() {
        Map<PubbFinalDrops.Kind, Integer> counts = new EnumMap<>(PubbFinalDrops.Kind.class);
        for (int roll = 1; roll <= 100; roll++) {
            counts.merge(PubbFinalDrops.kindFor(roll), 1, Integer::sum);
        }
        assertEquals(20, counts.get(PubbFinalDrops.Kind.TNT));
        assertEquals(28, counts.get(PubbFinalDrops.Kind.WITHER_SKULL), "the two skull ranges add up");
        assertEquals(20, counts.get(PubbFinalDrops.Kind.DRAGON_FIREBALL));
        assertEquals(8, counts.get(PubbFinalDrops.Kind.WITHER));
        assertEquals(8, counts.get(PubbFinalDrops.Kind.GHAST));
        assertEquals(8, counts.get(PubbFinalDrops.Kind.HARMING_POTION));
        assertEquals(8, counts.get(PubbFinalDrops.Kind.LEVITATION_POTION));
        assertEquals(100, counts.values().stream().mapToInt(Integer::intValue).sum());
        assertThrows(IllegalArgumentException.class, () -> PubbFinalDrops.kindFor(0));
        assertThrows(IllegalArgumentException.class, () -> PubbFinalDrops.kindFor(101));
    }

    @Test
    void theDropCoversTheWholeMap() {
        Random random = new Random(5L);
        boolean sawLeft = false;
        boolean sawRight = false;
        for (int index = 0; index < 2000; index++) {
            PubbFinalDrops.Drop drop = PubbFinalDrops.next(random);
            assertTrue(drop.x() >= PubbZonePlan.MAP_MIN && drop.x() <= PubbZonePlan.MAP_MAX);
            assertTrue(drop.z() >= PubbZonePlan.MAP_MIN && drop.z() <= PubbZonePlan.MAP_MAX);
            sawLeft |= drop.x() < -100;
            sawRight |= drop.x() > 100;
        }
        assertTrue(sawLeft && sawRight, "the samples must reach both sides of the map");
    }

    @Test
    void theIntervalStartsAtOneSixtyAndDecaysToTheFloor() {
        assertEquals(160, PubbFinalDrops.intervalAt(0));
        assertTrue(PubbFinalDrops.intervalAt(2800) >= 20);
        assertEquals(20, PubbFinalDrops.intervalAt(10_000));
        assertThrows(IllegalArgumentException.class, () -> PubbFinalDrops.intervalAt(-1));
    }
}
