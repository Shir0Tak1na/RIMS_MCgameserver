package io.github.shir0tak1na.rims.games.pubb.rocket;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/**
 * Locks the transcribed rocket rules: the seven types, their radii and damage, and the id mapping.
 */
class PubbRocketRulesTest {
    @Test
    void theSevenRocketsCarryTheLegacyNumbers() {
        for (PubbRocketRules.Type type : PubbRocketRules.Type.values()) {
            assertTrue(type.legacyType() >= 1 && type.legacyType() <= 7, type.toString());
        }
        assertEquals(7, PubbRocketRules.Type.values().length);
    }

    @Test
    void theImpactsMatchTheLegacyTables() {
        assertEquals(7, PubbRocketRules.of(PubbRocketRules.Type.EMT).radius());
        assertEquals(5, PubbRocketRules.of(PubbRocketRules.Type.SHOCKWAVE).radius());
        assertEquals(6.0D, PubbRocketRules.of(PubbRocketRules.Type.SHOCKWAVE).damage(), 1e-9D);
        assertEquals(6, PubbRocketRules.of(PubbRocketRules.Type.PURIFIER).radius());
        assertEquals(6, PubbRocketRules.of(PubbRocketRules.Type.IMPACT).radius());
        assertEquals(12.0D, PubbRocketRules.of(PubbRocketRules.Type.IMPACT).damage(), 1e-9D);
        assertEquals(0, PubbRocketRules.of(PubbRocketRules.Type.CLUSTER).radius());
    }

    @Test
    void theItemIdAndTagMappingsRoundTrip() {
        assertEquals(Optional.of(PubbRocketRules.Type.EMT),
                PubbRocketRules.fromItemId("rims:rocket_emt"));
        assertEquals(Optional.of(PubbRocketRules.Type.CLUSTER),
                PubbRocketRules.fromItemId("rims:rocket_cluster"));
        assertEquals(Optional.empty(), PubbRocketRules.fromItemId("rims:rocket_nope"));
        assertEquals(Optional.empty(), PubbRocketRules.fromItemId("minecraft:bow"));

        assertEquals(Optional.of(PubbRocketRules.Type.WARP), PubbRocketRules.fromTag("rims_rocket_warp"));
        assertEquals(Optional.empty(), PubbRocketRules.fromTag("other"));
    }

    @Test
    void badInputIsRejected() {
        assertThrows(NullPointerException.class, () -> PubbRocketRules.of(null));
        assertThrows(NullPointerException.class, () -> PubbRocketRules.fromItemId(null));
        assertThrows(NullPointerException.class, () -> PubbRocketRules.fromTag(null));
    }
}
