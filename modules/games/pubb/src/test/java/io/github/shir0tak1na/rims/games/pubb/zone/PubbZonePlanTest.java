package io.github.shir0tak1na.rims.games.pubb.zone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;

/**
 * Locks the ring geometry: the fixed-point convention, the odd-size rule, the tier table, the anchored
 * planner and the linear shrink.
 */
class PubbZonePlanTest {
    @Test
    void theTierSizesMatchTheLegacyPercentages() {
        assertEquals(PubbZonePlan.INITIAL_SIZE_MILLI, PubbZonePlan.targetSizeMilli(0));
        assertEquals(203_000, PubbZonePlan.targetSizeMilli(1));
        assertEquals(155_000, PubbZonePlan.targetSizeMilli(2));
        assertEquals(107_000, PubbZonePlan.targetSizeMilli(3));
        assertEquals(59_000, PubbZonePlan.targetSizeMilli(4));
        assertEquals(11_000, PubbZonePlan.targetSizeMilli(5), "the maintainer confirmed 11 as the final ring");
        assertEquals(0, PubbZonePlan.targetSizeMilli(6));
        for (int tier = 1; tier <= 5; tier++) {
            assertEquals(1, PubbZonePlan.targetSizeMilli(tier) / PubbZonePlan.MILLI % 2,
                    "tier " + tier + " must be odd blocks");
        }
        assertThrows(IllegalArgumentException.class, () -> PubbZonePlan.targetSizeMilli(-1));
        assertThrows(IllegalArgumentException.class, () -> PubbZonePlan.targetSizeMilli(7));
    }

    /** The centre sits on a block centre and the opening ring covers the whole map from any anchor. */
    @Test
    void theInitialRingCoversTheWholeMap() {
        PubbZonePlan.Ring ring = PubbZonePlan.initial(0, 0);

        assertEquals(500, ring.centerXMilli());
        assertEquals(PubbZonePlan.INITIAL_SIZE_MILLI, ring.sizeMilli());
        assertEquals(481, ring.sizeBlocks());
        assertTrue(ring.containsBlock(-120, -120));
        assertTrue(ring.containsBlock(119, 119));
        assertTrue(ring.containsBlock(0, 0));
        // The ring is far larger than the map, as in the legacy 481 opening.
        assertTrue(ring.containsBlock(200, 200));
    }

    /** Ten samples around the anchor, clamped to the map; the same seed picks the same centre. */
    @Test
    void thePlannerIsAnchoredDeterministicAndInside() {
        PubbZonePlan.Ring current = PubbZonePlan.initial(0, 0);
        PubbZonePlan.Ring first = PubbZonePlan.plan(0, 0, current.sizeMilli(), 1, 42L);
        PubbZonePlan.Ring second = PubbZonePlan.plan(0, 0, current.sizeMilli(), 1, 42L);

        assertEquals(first, second);
        assertEquals(203_000, first.sizeMilli());
        // The target ring must sit inside the current one and inside the map.
        assertTrue(Math.abs(first.centerBlockX()) * 2 + first.sizeBlocks() <= current.sizeBlocks(),
                "inside the current ring on x: " + first);
        assertTrue(Math.abs(first.centerBlockZ()) * 2 + first.sizeBlocks() <= current.sizeBlocks(),
                "inside the current ring on z: " + first);
        int mapOff = (first.sizeBlocks() - 1) / 2;
        assertTrue(first.centerBlockX() >= PubbZonePlan.MAP_MIN + mapOff
                && first.centerBlockX() <= PubbZonePlan.MAP_MAX - mapOff, "inside the map on x");
        assertTrue(first.centerBlockZ() >= PubbZonePlan.MAP_MIN + mapOff
                && first.centerBlockZ() <= PubbZonePlan.MAP_MAX - mapOff, "inside the map on z");

        // A different seed usually lands elsewhere.
        boolean differs = false;
        for (long seed = 0L; seed < 20L; seed++) {
            if (!PubbZonePlan.plan(0, 0, current.sizeMilli(), 1, seed).equals(first)) {
                differs = true;
                break;
            }
        }
        assertTrue(differs, "the seed must matter");
    }

    /** The deathmatch ring is size zero at the anchor. */
    @Test
    void theDeathmatchRingCollapsesToTheAnchor() {
        PubbZonePlan.Ring ring = PubbZonePlan.plan(37, -8, 11_000, 6, 0L);

        assertEquals(0, ring.sizeMilli());
        assertEquals(37, ring.centerBlockX());
        assertEquals(-8, ring.centerBlockZ());
        assertTrue(ring.containsBlock(37, -8));
        assertFalse(ring.containsBlock(38, -8));
    }

    /** The shrink interpolates the four edges linearly, so tick 0 and tick T are the two rings. */
    @Test
    void theShrinkInterpolatesLinearly() {
        PubbZonePlan.Ring from = PubbZonePlan.initial(0, 0);
        PubbZonePlan.Ring to = new PubbZonePlan.Ring(from.centerXMilli(), from.centerZMilli(), 203_000);

        assertEquals(from, from.interpolateTo(to, 0, 900));
        assertEquals(to, from.interpolateTo(to, 900, 900));
        PubbZonePlan.Ring half = from.interpolateTo(to, 450, 900);
        assertEquals((from.sizeMilli() + to.sizeMilli()) / 2, half.sizeMilli());
        assertThrows(IllegalArgumentException.class, () -> from.interpolateTo(to, 901, 900));
        assertThrows(IllegalArgumentException.class, () -> from.interpolateTo(to, 0, 0));
    }

    @Test
    void theTierTablesMatchTheLegacy() {
        assertEquals(10, PubbZonePlan.baseDamage(1));
        assertEquals(50, PubbZonePlan.baseDamage(2));
        assertEquals(75, PubbZonePlan.baseDamage(3));
        assertEquals(100, PubbZonePlan.baseDamage(4));
        assertEquals(125, PubbZonePlan.baseDamage(5));
        assertEquals(150, PubbZonePlan.baseDamage(6));

        assertEquals(900, PubbZonePlan.shrinkTicks(1));
        assertEquals(900, PubbZonePlan.shrinkTicks(2));
        assertEquals(900, PubbZonePlan.shrinkTicks(3));
        assertEquals(1200, PubbZonePlan.shrinkTicks(4));
        assertEquals(1200, PubbZonePlan.shrinkTicks(5));
        assertEquals(1200, PubbZonePlan.shrinkTicks(6));
        assertThrows(IllegalArgumentException.class, () -> PubbZonePlan.baseDamage(0));
        assertThrows(IllegalArgumentException.class, () -> PubbZonePlan.shrinkTicks(7));
    }

    @Test
    void aRingSmallerThanTheTargetIsRejected() {
        assertThrows(IllegalArgumentException.class,
                () -> PubbZonePlan.plan(0, 0, 11_000, 1, 0L));
        assertFalse(new PubbZonePlan.Ring(0, 0, 0).containsBlock(0, 0), "a zero ring holds no centre");
    }
}
