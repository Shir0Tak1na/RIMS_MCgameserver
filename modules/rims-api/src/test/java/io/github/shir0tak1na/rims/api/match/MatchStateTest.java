package io.github.shir0tak1na.rims.api.match;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Locks the eight legacy {@code rims_game} objective codes and the out-of-range contract. */
class MatchStateTest {
    @Test
    void pinsTheLegacyObjectiveCodes() {
        assertEquals(8, MatchState.values().length);
        assertEquals(0, MatchState.IDLE.code());
        assertEquals(1, MatchState.CLEARING.code());
        assertEquals(2, MatchState.BUILDING.code());
        assertEquals(3, MatchState.AIRDROP.code());
        assertEquals(4, MatchState.RUNNING.code());
        assertEquals(5, MatchState.FINAL.code());
        assertEquals(6, MatchState.SETTLE.code());
        assertEquals(7, MatchState.DEATHMATCH.code());
    }

    @Test
    void roundTripsEveryCodeThroughFromCode() {
        for (MatchState state : MatchState.values()) {
            assertEquals(Optional.of(state), MatchState.fromCode(state.code()), state.toString());
        }
    }

    @Test
    void rejectsCodesOutsideTheLegacyRange() {
        assertEquals(Optional.empty(), MatchState.fromCode(-1));
        assertEquals(Optional.empty(), MatchState.fromCode(8));
        assertEquals(Optional.empty(), MatchState.fromCode(99));
        assertTrue(MatchState.fromCode(Integer.MIN_VALUE).isEmpty());
    }
}
