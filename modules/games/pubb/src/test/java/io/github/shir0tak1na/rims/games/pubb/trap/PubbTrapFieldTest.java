package io.github.shir0tak1na.rims.games.pubb.trap;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Locks the trap rules and the field: arming, radius, single trigger and owner cleanup.
 */
class PubbTrapFieldTest {
    private static final PubbTrapField.Viewer INSIDE =
            new PubbTrapField.Viewer("alice", 0.5D, 0.5D);
    private static final PubbTrapField.Viewer OUTSIDE =
            new PubbTrapField.Viewer("bob", 30.5D, 30.5D);

    @Test
    void theFourTrapsMatchTheLegacyRules() {
        assertEquals(1, PubbTrapRules.Type.MINE.legacyType());
        assertEquals(2, PubbTrapRules.Type.PITFALL.legacyType());
        assertEquals(3, PubbTrapRules.Type.DREAD.legacyType());
        assertEquals(4, PubbTrapRules.Type.REVEAL.legacyType());
        assertEquals(2, PubbTrapRules.Type.MINE.radius());
        assertEquals(3, PubbTrapRules.Type.PITFALL.radius());
        assertEquals(3, PubbTrapRules.Type.DREAD.radius());
        assertEquals(14, PubbTrapRules.Type.REVEAL.radius());
        assertEquals(20, PubbTrapRules.ARM_TICKS);
        assertEquals(Optional.of(PubbTrapRules.Type.DREAD),
                PubbTrapRules.fromItemId("rims:trap_dread"));
        assertEquals(Optional.empty(), PubbTrapRules.fromItemId("rims:trap_nope"));
    }

    @Test
    void aTrapArmsAfterTwentyTicks() {
        PubbTrapField field = new PubbTrapField();
        PubbTrapField.Trap trap = field.place(PubbTrapRules.Type.DREAD, 0, 100, 0, "alice");
        assertEquals(1, field.size());

        for (int tick = 1; tick < PubbTrapRules.ARM_TICKS; tick++) {
            assertTrue(field.tick(List.of(INSIDE)).isEmpty(), "tick " + tick);
        }
        assertEquals(1, field.size(), "still armed no trigger before the arm tick");

        List<PubbTrapField.Triggered> fired = field.tick(List.of(INSIDE));
        assertEquals(1, fired.size());
        assertEquals(trap.id(), fired.get(0).trap().id());
        assertEquals("alice", fired.get(0).viewer().id());
        assertEquals(0, field.size(), "a triggered trap is removed");
    }

    @Test
    void theRadiusDecidesTheTrigger() {
        PubbTrapField mine = new PubbTrapField();
        mine.place(PubbTrapRules.Type.MINE, 0, 100, 0, "alice");
        for (int tick = 0; tick < PubbTrapRules.ARM_TICKS; tick++) {
            mine.tick(List.of());
        }
        assertTrue(mine.tick(List.of(new PubbTrapField.Viewer("bob", 3.0D, 0.5D))).isEmpty(),
                "three blocks is outside the mine radius of two");
        assertEquals(1, mine.tick(List.of(new PubbTrapField.Viewer("bob", 2.0D, 0.5D))).size());

        PubbTrapField reveal = new PubbTrapField();
        reveal.place(PubbTrapRules.Type.REVEAL, 0, 100, 0, "alice");
        for (int tick = 0; tick < PubbTrapRules.ARM_TICKS; tick++) {
            reveal.tick(List.of());
        }
        assertEquals(1, reveal.tick(List.of(new PubbTrapField.Viewer("bob", 13.0D, 0.5D))).size(),
                "fourteen blocks is inside the reveal radius");
    }

    @Test
    void oneTrapFiresOnceAndOwnerCleanupRemovesTheRest() {
        PubbTrapField field = new PubbTrapField();
        field.place(PubbTrapRules.Type.DREAD, 0, 100, 0, "alice");
        field.place(PubbTrapRules.Type.PITFALL, 5, 100, 5, "alice");
        field.place(PubbTrapRules.Type.MINE, 40, 100, 40, "bob");

        assertEquals(2, field.removeOwner("alice"));
        assertEquals(1, field.size());
        assertEquals(0, field.removeOwner("nobody"));

        for (int tick = 0; tick < PubbTrapRules.ARM_TICKS; tick++) {
            field.tick(List.of());
        }
        assertEquals(1, field.tick(List.of(new PubbTrapField.Viewer("bob", 40.5D, 40.5D))).size());
        assertTrue(field.tick(List.of(new PubbTrapField.Viewer("bob", 40.5D, 40.5D))).isEmpty(),
                "the trap is gone after firing");
        field.clear();
        assertEquals(0, field.size());
    }

    @Test
    void badInputIsRejected() {
        PubbTrapField field = new PubbTrapField();
        assertThrows(NullPointerException.class, () -> field.place(null, 0, 0, 0, "a"));
        assertThrows(NullPointerException.class, () -> field.place(PubbTrapRules.Type.MINE, 0, 0, 0, null));
        assertThrows(NullPointerException.class, () -> field.tick(null));
        assertThrows(NullPointerException.class, () -> field.removeOwner(null));
        assertFalse(field.place(PubbTrapRules.Type.MINE, 0, 0, 0, "a").armed());
    }
}
