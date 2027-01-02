package io.github.shir0tak1na.rims.games.pubb.zone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * Locks the damage cadence: one application per second outside, reset on re-entry, distance on top.
 */
class PubbZoneDamageTest {
    private static final UUID ALICE = UUID.fromString("00000000-0000-0000-0000-0000000000b1");

    @Test
    void damageLandsOnceASecondAndResetsInside() {
        PubbZoneDamage damage = new PubbZoneDamage();

        for (int tick = 1; tick < PubbZoneDamage.DAMAGE_INTERVAL_TICKS; tick++) {
            assertEquals(0.0D, damage.observe(ALICE, true, 0.0D, 1), 1e-9D, "tick " + tick);
        }
        // The twentieth tick is the first application: tier 1 base 10 at 100%.
        assertEquals(10.05D, damage.observe(ALICE, true, 0.0D, 1), 1e-9D);
        assertEquals(20, damage.outsideTicks(ALICE));

        assertEquals(0.0D, damage.observe(ALICE, false, 0.0D, 1), 1e-9D);
        assertEquals(0, damage.outsideTicks(ALICE), "stepping inside restarts the timer");
    }

    @Test
    void theTimeAndDistanceTermsBothRaiseTheDamage() {
        PubbZoneDamage damage = new PubbZoneDamage();
        double first = 0.0D;
        for (int tick = 1; tick <= 400; tick++) {
            double applied = damage.observe(ALICE, true, 10.0D, 2);
            if (applied > 0.0D && first == 0.0D) {
                first = applied;
            }
        }
        // 400 ticks = 20 s -> +10% time; 10 blocks -> +50% distance; tier 2 base 50.
        assertTrue(first > 0.0D);
        assertEquals(50.0D * (100.5D + 150.0D - 100.0D) / 100.0D, first, 1e-6D);
    }

    @Test
    void forgettingAndClearingDropTheTimers() {
        PubbZoneDamage damage = new PubbZoneDamage();
        for (int tick = 0; tick < 25; tick++) {
            damage.observe(ALICE, true, 0.0D, 1);
        }
        assertEquals(25, damage.outsideTicks(ALICE));

        damage.forget(ALICE);
        assertEquals(0, damage.outsideTicks(ALICE));

        for (int tick = 0; tick < 5; tick++) {
            damage.observe(ALICE, true, 0.0D, 1);
        }
        damage.clear();
        assertEquals(0, damage.outsideTicks(ALICE));
    }

    @Test
    void badInputIsRejected() {
        PubbZoneDamage damage = new PubbZoneDamage();
        assertThrows(NullPointerException.class, () -> damage.observe(null, true, 0.0D, 1));
        assertThrows(IllegalArgumentException.class, () -> PubbZoneExposure.damage(1.0D, -1L, 0.0D));
    }
}
