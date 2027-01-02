package io.github.shir0tak1na.rims.games.pubb.items;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Locks the per-shot record R-001 added: the weapon belongs to the projectile, not to the hand the
 * attacker happens to hold when it lands.
 */
class PubbProjectileWeaponsTest {
    private static final UUID ARROW = UUID.fromString("00000000-0000-0000-0000-0000000000a1");
    private static final UUID OTHER_ARROW = UUID.fromString("00000000-0000-0000-0000-0000000000a2");
    private static final UUID ALICE = UUID.fromString("00000000-0000-0000-0000-0000000000b1");
    private static final UUID BOB = UUID.fromString("00000000-0000-0000-0000-0000000000b2");

    @Test
    void aRecordedShotAnswersWithItsTool() {
        PubbProjectileWeapons shots = new PubbProjectileWeapons();
        shots.fired(ARROW, ALICE, PubbInterferenceRules.Tool.QILIN_BOW, 100L);

        assertEquals(Optional.of(PubbInterferenceRules.Tool.QILIN_BOW), shots.toolOf(ARROW, 140L));
        assertEquals(ALICE, shots.shotOf(ARROW).orElseThrow().shooter());
        assertEquals(100L, shots.shotOf(ARROW).orElseThrow().tick());
        assertEquals(1, shots.size());
    }

    @Test
    void anUnknownProjectileHasNoShot() {
        PubbProjectileWeapons shots = new PubbProjectileWeapons();

        assertEquals(Optional.empty(), shots.toolOf(ARROW, 0L));
        assertFalse(shots.forgotten(ARROW));
        assertEquals(0, shots.size());
    }

    /** A record older than the maximum age is ignored and dropped by the lookup that noticed it. */
    @Test
    void aStaleShotIsIgnoredAndDropped() {
        PubbProjectileWeapons shots = new PubbProjectileWeapons();
        shots.fired(ARROW, ALICE, PubbInterferenceRules.Tool.QILIN_BOW, 10L);

        assertEquals(Optional.of(PubbInterferenceRules.Tool.QILIN_BOW),
                shots.toolOf(ARROW, 10L + PubbProjectileWeapons.MAX_AGE_TICKS));
        assertEquals(1, shots.size());

        assertEquals(Optional.empty(),
                shots.toolOf(ARROW, 11L + PubbProjectileWeapons.MAX_AGE_TICKS));
        assertEquals(0, shots.size(), "a stale record is dropped when the lookup sees it");
    }

    @Test
    void forgettingOneProjectileLeavesTheOthers() {
        PubbProjectileWeapons shots = new PubbProjectileWeapons();
        shots.fired(ARROW, ALICE, PubbInterferenceRules.Tool.QILIN_BOW, 0L);
        shots.fired(OTHER_ARROW, BOB, PubbInterferenceRules.Tool.QILIN_BOW, 0L);

        assertTrue(shots.forgotten(ARROW));
        assertFalse(shots.forgotten(ARROW));
        assertEquals(Optional.empty(), shots.toolOf(ARROW, 0L));
        assertEquals(Optional.of(PubbInterferenceRules.Tool.QILIN_BOW), shots.toolOf(OTHER_ARROW, 0L));
    }

    /** Two shooters in the same tick keep their own records; the key is the projectile, not the player. */
    @Test
    void twoShootersDoNotShareRecords() {
        PubbProjectileWeapons shots = new PubbProjectileWeapons();
        shots.fired(ARROW, ALICE, PubbInterferenceRules.Tool.QILIN_BOW, 5L);
        shots.fired(OTHER_ARROW, BOB, PubbInterferenceRules.Tool.POLLUTION_SWORD, 5L);

        assertEquals(ALICE, shots.shotOf(ARROW).orElseThrow().shooter());
        assertEquals(BOB, shots.shotOf(OTHER_ARROW).orElseThrow().shooter());
        assertEquals(PubbInterferenceRules.Tool.QILIN_BOW, shots.shotOf(ARROW).orElseThrow().tool());
        assertEquals(PubbInterferenceRules.Tool.POLLUTION_SWORD,
                shots.shotOf(OTHER_ARROW).orElseThrow().tool());
    }

    @Test
    void pruneDropsOnlyTheStaleShots() {
        PubbProjectileWeapons shots = new PubbProjectileWeapons();
        shots.fired(ARROW, ALICE, PubbInterferenceRules.Tool.QILIN_BOW, 0L);
        shots.fired(OTHER_ARROW, BOB, PubbInterferenceRules.Tool.QILIN_BOW,
                PubbProjectileWeapons.MAX_AGE_TICKS);

        assertEquals(1, shots.prune(PubbProjectileWeapons.MAX_AGE_TICKS + 1L));
        assertEquals(1, shots.size());
        assertEquals(Optional.of(PubbInterferenceRules.Tool.QILIN_BOW),
                shots.toolOf(OTHER_ARROW, PubbProjectileWeapons.MAX_AGE_TICKS + 2L));
    }

    @Test
    void clearForgetsEverything() {
        PubbProjectileWeapons shots = new PubbProjectileWeapons();
        shots.fired(ARROW, ALICE, PubbInterferenceRules.Tool.QILIN_BOW, 0L);

        shots.clear();

        assertEquals(0, shots.size());
        assertEquals(Optional.empty(), shots.toolOf(ARROW, 0L));
        assertEquals("PubbProjectileWeapons[shots=0]", shots.toString());
    }

    @Test
    void badInputIsRejected() {
        PubbProjectileWeapons shots = new PubbProjectileWeapons();

        assertThrows(NullPointerException.class,
                () -> shots.fired(null, ALICE, PubbInterferenceRules.Tool.QILIN_BOW, 0L));
        assertThrows(NullPointerException.class,
                () -> shots.fired(ARROW, null, PubbInterferenceRules.Tool.QILIN_BOW, 0L));
        assertThrows(NullPointerException.class, () -> shots.fired(ARROW, ALICE, null, 0L));
        assertThrows(IllegalArgumentException.class,
                () -> shots.fired(ARROW, ALICE, PubbInterferenceRules.Tool.QILIN_BOW, -1L));
        assertThrows(NullPointerException.class, () -> shots.toolOf(null, 0L));
        assertThrows(NullPointerException.class, () -> shots.shotOf(null));
        assertThrows(NullPointerException.class, () -> shots.forgotten(null));
        assertEquals(0, shots.size());
    }
}
