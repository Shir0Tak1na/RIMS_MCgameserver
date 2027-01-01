package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.shir0tak1na.rims.api.match.MatchFlow;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextColor;
import org.junit.jupiter.api.Test;

/**
 * Locks the one elimination chain every caller shares: the roster change, the spectator switch, the
 * spectator spawn, the single announcement, the remembered last elimination and the four outcomes.
 */
class RimsEliminationChainTest {
    private static RimsMatchOffice running(String... ids) {
        RimsMatchOffice office = new RimsMatchOffice(new MatchFlow());
        for (String id : ids) {
            office.join(id);
        }
        assertTrue(office.beginRunning().isEmpty());
        return office;
    }

    @Test
    void anOnlineEliminationRunsEverySideEffectExactlyOnce() {
        RimsMatchOffice office = running("alice", "bob");
        RecordingEliminationEffects effects = new RecordingEliminationEffects("alice", "bob");

        EliminationOutcome outcome = RimsEliminationChain.eliminate(office, "bob", effects);

        assertEquals(EliminationOutcome.Kind.ELIMINATED, outcome.kind());
        assertEquals("bob", outcome.id());
        assertEquals(1, outcome.alive());
        assertTrue(outcome.eliminated());
        assertTrue(outcome.rosterChanged());
        assertEquals(2, office.roster().matchPlayers());
        assertEquals(1, office.roster().aliveCount());
        assertEquals(List.of("alice"), office.roster().aliveIds());
        assertEquals(Optional.of("bob"), office.lastEliminated());
        assertEquals(1, office.eliminatedCount());
        assertEquals(List.of("bob"), effects.spectators());
        assertEquals(List.of("[PUBB] bob 被淘汰"), effects.broadcasts());
    }

    /**
     * The announcement is player-visible chat: red, and not one character different. A bare
     * {@code Component.literal} rendered white on the live client, which is the reported bug.
     */
    @Test
    void theEliminationAnnouncementIsRedAndKeepsItsWording() {
        RimsMatchOffice office = running("alice", "bob");
        RecordingEliminationEffects effects = new RecordingEliminationEffects("alice", "bob");

        RimsEliminationChain.eliminate(office, "bob", effects);

        List<Component> announcements = effects.broadcastComponents();
        assertEquals(1, announcements.size(), () -> announcements.toString());
        Component line = announcements.getFirst();
        assertEquals("[PUBB] bob 被淘汰", line.getString());
        assertEquals(TextColor.fromLegacyFormat(ChatFormatting.RED), line.getStyle().getColor());
    }

    @Test
    void aRepeatedEliminationChangesNothingAndAnnouncesNothing() {
        RimsMatchOffice office = running("alice", "bob");
        RecordingEliminationEffects effects = new RecordingEliminationEffects("alice", "bob");
        assertEquals(EliminationOutcome.Kind.ELIMINATED,
                RimsEliminationChain.eliminate(office, "bob", effects).kind());

        EliminationOutcome again = RimsEliminationChain.eliminate(office, "bob", effects);

        assertEquals(EliminationOutcome.Kind.ALREADY_ELIMINATED, again.kind());
        assertFalse(again.eliminated());
        assertFalse(again.rosterChanged());
        assertEquals(1, again.alive());
        assertEquals(2, office.roster().matchPlayers());
        assertEquals(1, office.roster().aliveCount());
        assertEquals(1, office.eliminatedCount());
        assertEquals(Optional.of("bob"), office.lastEliminated());
        assertEquals(List.of("bob"), effects.spectators());
        assertEquals(List.of("[PUBB] bob 被淘汰"), effects.broadcasts());
    }

    @Test
    void anOfflineParticipantOnlyLosesTheRosterEntry() {
        RimsMatchOffice office = running("alice", "bob");
        RecordingEliminationEffects effects = RecordingEliminationEffects.nobodyOnline();

        EliminationOutcome outcome = RimsEliminationChain.eliminate(office, "bob", effects);

        assertEquals(EliminationOutcome.Kind.ELIMINATED_OFFLINE, outcome.kind());
        assertTrue(outcome.eliminated());
        assertEquals(1, outcome.alive());
        assertEquals(2, office.roster().matchPlayers());
        assertEquals(1, office.roster().aliveCount());
        assertEquals(Optional.of("bob"), office.lastEliminated());
        // Nobody to switch, move or tell.
        assertEquals(List.of(), effects.spectators());
        assertEquals(List.of(), effects.broadcasts());
    }

    @Test
    void aMissingArenaStillSwitchesTheParticipantToSpectator() {
        RimsMatchOffice office = running("alice", "bob");
        RecordingEliminationEffects effects = new RecordingEliminationEffects("alice", "bob")
                .withArenaMissing();

        EliminationOutcome outcome = RimsEliminationChain.eliminate(office, "bob", effects);

        assertEquals(EliminationOutcome.Kind.ELIMINATED, outcome.kind());
        assertTrue(outcome.eliminated());
        // The switch ran even though the teleport could not; the elimination still stands.
        assertEquals(List.of("bob"), effects.spectators());
        assertEquals(List.of("[PUBB] bob 被淘汰"), effects.broadcasts());
        assertEquals(1, office.roster().aliveCount());
        assertEquals(1, outcome.alive());
    }

    @Test
    void anUnknownIdIsNotEliminated() {
        RimsMatchOffice office = running("alice", "bob");
        RecordingEliminationEffects effects = new RecordingEliminationEffects("alice", "bob", "carol");

        EliminationOutcome outcome = RimsEliminationChain.eliminate(office, "carol", effects);

        assertEquals(EliminationOutcome.Kind.NOT_PARTICIPANT, outcome.kind());
        assertFalse(outcome.eliminated());
        assertEquals(2, outcome.alive());
        assertEquals(2, office.roster().matchPlayers());
        assertEquals(2, office.roster().aliveCount());
        assertEquals(Optional.empty(), office.lastEliminated());
        assertEquals(List.of(), effects.spectators());
        assertEquals(List.of(), effects.broadcasts());
    }

    @Test
    void anInvalidIdOrANullEffectIsRejected() {
        RimsMatchOffice office = running("alice");
        RecordingEliminationEffects effects = new RecordingEliminationEffects("alice");

        assertThrows(NullPointerException.class,
                () -> RimsEliminationChain.eliminate(office, null, effects));
        assertThrows(IllegalArgumentException.class,
                () -> RimsEliminationChain.eliminate(office, " ", effects));
        assertThrows(NullPointerException.class,
                () -> RimsEliminationChain.eliminate(office, "alice", null));
        assertThrows(NullPointerException.class,
                () -> RimsEliminationChain.eliminate(null, "alice", effects));
        assertEquals(1, office.roster().aliveCount());
        assertEquals(List.of(), effects.broadcasts());
    }
}
