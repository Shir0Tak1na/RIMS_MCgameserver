package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.shir0tak1na.rims.api.match.MatchFlow;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Locks the respawn correction the live server needed: an eliminated participant is switched back
 * to spectator <em>and</em> sent to the arena spectator spawn, a missing arena only re-applies the
 * game mode, and a survivor is never touched.
 */
class RimsRespawnRecoveryTest {
    private static RimsMatchOffice running(String... ids) {
        RimsMatchOffice office = new RimsMatchOffice(new MatchFlow());
        for (String id : ids) {
            office.join(id);
        }
        assertTrue(office.beginRunning().isEmpty());
        return office;
    }

    /** The reported bug: respawning must also move the player back into the arena, not only re-hide them. */
    @Test
    void anEliminatedParticipantIsReAppliedAndSentBackToTheSpectatorSpawn() {
        RimsMatchOffice office = running("alice", "bob");
        RimsEliminationChain.eliminate(office, "bob", new RecordingEliminationEffects("alice", "bob"));
        RecordingRespawnEffects effects = new RecordingRespawnEffects();

        RimsRespawnRecovery.Outcome outcome = RimsRespawnRecovery.recover(office, "bob", effects);

        assertEquals(RimsRespawnRecovery.Outcome.PARKED, outcome);
        assertEquals(List.of("bob"), effects.spectators());
        assertEquals(List.of("bob"), effects.teleports());
    }

    /** A missing arena still hides the participant; the teleport is the only effect that is skipped. */
    @Test
    void aMissingArenaOnlyReAppliesTheSpectatorMode() {
        RimsMatchOffice office = running("alice", "bob");
        RimsEliminationChain.eliminate(office, "bob", new RecordingEliminationEffects("alice", "bob"));
        RecordingRespawnEffects effects = new RecordingRespawnEffects().withArenaMissing();

        RimsRespawnRecovery.Outcome outcome = RimsRespawnRecovery.recover(office, "bob", effects);

        assertEquals(RimsRespawnRecovery.Outcome.SPECTATOR_ONLY, outcome);
        assertEquals(List.of("bob"), effects.spectators());
        assertEquals(List.of(), effects.teleports());
    }

    /** A survivor respawns normally: neither effect may run. */
    @Test
    void aSurvivorIsLeftExactlyWhereTheyRespawned() {
        RimsMatchOffice office = running("alice", "bob");
        RimsEliminationChain.eliminate(office, "bob", new RecordingEliminationEffects("alice", "bob"));
        RecordingRespawnEffects effects = new RecordingRespawnEffects();

        RimsRespawnRecovery.Outcome outcome = RimsRespawnRecovery.recover(office, "alice", effects);

        assertEquals(RimsRespawnRecovery.Outcome.NOT_ELIMINATED, outcome);
        assertEquals(List.of(), effects.spectators());
        assertEquals(List.of(), effects.teleports());
    }

    /** The correction never changes the roster: the participant stays eliminated. */
    @Test
    void theRosterIsNotTouched() {
        RimsMatchOffice office = running("alice", "bob");
        RimsEliminationChain.eliminate(office, "bob", new RecordingEliminationEffects("alice", "bob"));

        RimsRespawnRecovery.recover(office, "bob", new RecordingRespawnEffects());
        RimsRespawnRecovery.recover(office, "bob", new RecordingRespawnEffects());

        assertEquals(2, office.roster().matchPlayers());
        assertEquals(1, office.roster().aliveCount());
        assertEquals(List.of("alice"), office.roster().aliveIds());
    }

    @Test
    void nullAndBlankInputsAreRejected() {
        RimsMatchOffice office = running("alice", "bob");
        RecordingRespawnEffects effects = new RecordingRespawnEffects();

        assertThrows(NullPointerException.class, () -> RimsRespawnRecovery.recover(null, "bob", effects));
        assertThrows(NullPointerException.class, () -> RimsRespawnRecovery.recover(office, null, effects));
        assertThrows(NullPointerException.class, () -> RimsRespawnRecovery.recover(office, "bob", null));
        assertThrows(IllegalArgumentException.class, () -> RimsRespawnRecovery.recover(office, " ", effects));
        assertEquals(List.of(), effects.spectators());
        assertEquals(List.of(), effects.teleports());
    }
}
