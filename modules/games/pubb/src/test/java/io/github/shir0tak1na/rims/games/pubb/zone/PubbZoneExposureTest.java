package io.github.shir0tak1na.rims.games.pubb.zone;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

/**
 * Locks the confirmed damage model: 1%/2 s up to 300%, 5%/block up to 300%, total capped at 400%.
 */
class PubbZoneExposureTest {
    private static final double TOLERANCE = 1e-9D;

    @Test
    void theTimeRuleAddsOnePercentEveryTwoSecondsUpToThreeHundred() {
        assertEquals(100.0D, PubbZoneExposure.percent(0L, 0.0D), TOLERANCE);
        assertEquals(101.0D, PubbZoneExposure.percent(40L, 0.0D), TOLERANCE, "2 s = +1%");
        assertEquals(200.0D, PubbZoneExposure.percent(200L * 20L, 0.0D), TOLERANCE, "200 s = +100%");
        assertEquals(300.0D, PubbZoneExposure.percent(400L * 20L, 0.0D), TOLERANCE, "400 s = 300%");
        assertEquals(300.0D, PubbZoneExposure.percent(10L * 60L * 20L, 0.0D), TOLERANCE, "capped at 300%");
    }

    @Test
    void theDistanceRuleAddsFivePercentPerBlockUpToThreeHundred() {
        assertEquals(105.0D, PubbZoneExposure.percent(0L, 1.0D), TOLERANCE);
        assertEquals(102.5D, PubbZoneExposure.percent(0L, 0.5D), TOLERANCE, "half a block is 2.5%");
        assertEquals(300.0D, PubbZoneExposure.percent(0L, 40.0D), TOLERANCE, "40 blocks = 300%");
        assertEquals(300.0D, PubbZoneExposure.percent(0L, 500.0D), TOLERANCE, "capped at 300%");
        assertEquals(100.0D, PubbZoneExposure.percent(0L, -3.0D), TOLERANCE, "inside adds nothing");
    }

    /** Both rules add their own bonus, and the total may never exceed 400%. */
    @Test
    void theTotalIsCappedAtFourHundred() {
        // 400 s (+200%) and 40 blocks (+200%) would add up to 500%, the cap brings it to 400%.
        assertEquals(400.0D, PubbZoneExposure.percent(400L * 20L, 40.0D), TOLERANCE);
        assertEquals(400.0D, PubbZoneExposure.percent(10L * 60L * 20L, 500.0D), TOLERANCE);
        // A milder combination stays below the cap: 100 s (+50%) and 10 blocks (+50%) = 200%.
        assertEquals(200.0D, PubbZoneExposure.percent(100L * 20L, 10.0D), TOLERANCE);
    }

    @Test
    void theDamageScalesWithTheBase() {
        assertEquals(100.0D, PubbZoneExposure.damage(100.0D, 0L, 0.0D), TOLERANCE, "100% = the base damage");
        assertEquals(300.0D, PubbZoneExposure.damage(100.0D, 400L * 20L, 0.0D), TOLERANCE);
        assertEquals(400.0D, PubbZoneExposure.damage(100.0D, 400L * 20L, 40.0D), TOLERANCE);
        assertEquals(375.0D, PubbZoneExposure.damage(125.0D, 400L * 20L, 0.0D), TOLERANCE);
        assertEquals(0.0D, PubbZoneExposure.damage(0.0D, 400L * 20L, 40.0D), TOLERANCE);
    }

    @Test
    void badInputIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> PubbZoneExposure.percent(-1L, 0.0D));
        assertThrows(IllegalArgumentException.class, () -> PubbZoneExposure.damage(-1.0D, 0L, 0.0D));
    }
}
