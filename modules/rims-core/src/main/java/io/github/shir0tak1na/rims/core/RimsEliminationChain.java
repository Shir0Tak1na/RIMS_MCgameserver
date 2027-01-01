package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.api.match.MatchRosterView;
import io.github.shir0tak1na.rims.api.match.MatchState;
import java.util.Objects;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The one elimination chain: validate, drop the participant from the roster, switch them to
 * spectator, park them at the arena spectator spawn, announce the elimination, remember it.
 *
 * <h2>One entry, two callers</h2>
 * <p>The legacy datapack ran {@code pubb:game/eliminate} from {@code check.mcfunction} when a
 * participant died, and the same function was reachable from the operator command. The mod keeps
 * that shape: the death listener and {@code /pubbgame eliminate} both end up here, so a manual
 * elimination can no longer update the roster without the spectator switch, the teleport and the
 * broadcast, and {@code /pubbgame status} reports both paths identically.</p>
 *
 * <h2>Order of the side effects</h2>
 * <ol>
 *   <li>the roster elimination - once it returns {@code true} the survivor count is final;</li>
 *   <li>the spectator switch and the arena teleport, which also run when the arena is missing
 *       (the game mode is applied regardless, so nobody keeps fighting);</li>
 *   <li>the public announcement, exactly once per eliminated participant;</li>
 *   <li>the office's remembered last elimination, written by
 *       {@link RimsMatchOffice#eliminate(String)} itself.</li>
 * </ol>
 *
 * <p>The round outcome is not decided here: the already-mounted one-shot decision in
 * {@link RimsMatchOffice#tick()} reports it on the next tick, exactly like a death.</p>
 *
 * <h2>Offline participants</h2>
 * <p>A participant without an online player is still eliminated - the roster must not keep a
 * survivor who is not there - but there is nobody to switch, teleport or tell, so the chain only
 * logs a warning. The caller still succeeds: an operator never has to guess whether a
 * disconnecting participant was recorded.</p>
 *
 * <p>Pure Java: no Minecraft type is imported, the server side arrives as
 * {@link RimsEliminationEffects}. Server thread only.</p>
 */
final class RimsEliminationChain {
    private static final Logger LOGGER = LoggerFactory.getLogger(RimsCore.MOD_ID);

    private RimsEliminationChain() {
    }

    /**
     * Eliminates one participant through the full chain, or reports why it did not.
     *
     * <p>Idempotent: a participant that is no longer alive, and an id that is not registered, both
     * return an outcome that changed nothing, so a repeated death event or a repeated command never
     * announces a second elimination or decrements the survivor count twice.</p>
     *
     * @param office the round the participant belongs to
     * @param id participant id
     * @param effects the server-side half of the elimination
     * @return what the attempt did and how many survivors are left
     * @throws NullPointerException when {@code office} or {@code effects} is {@code null}, or when
     *         {@code id} is {@code null}
     * @throws IllegalArgumentException when {@code id} is blank
     */
    static EliminationOutcome eliminate(RimsMatchOffice office, String id, RimsEliminationEffects effects) {
        Objects.requireNonNull(office, "office");
        Objects.requireNonNull(effects, "effects");
        MatchRosterView roster = office.roster();
        if (!roster.isParticipant(id)) {
            return new EliminationOutcome(EliminationOutcome.Kind.NOT_PARTICIPANT, id, roster.aliveCount());
        }
        if (!roster.isAlive(id)) {
            return new EliminationOutcome(EliminationOutcome.Kind.ALREADY_ELIMINATED, id, roster.aliveCount());
        }
        // The online lookup happens before the roster changes: a player who disconnects between the
        // two calls is still recorded as eliminated, never as a half-done elimination.
        boolean online = effects.isOnline(id);
        if (!office.eliminate(id)) {
            // Defensive: the roster disagreed with the alive set it just reported. Never announce it.
            return new EliminationOutcome(EliminationOutcome.Kind.ALREADY_ELIMINATED, id, roster.aliveCount());
        }
        int alive = roster.aliveCount();
        MatchState state = office.flow().state();
        if (!online) {
            LOGGER.warn("[RIMS] {} eliminated {} while offline: roster updated, no spectator switch or broadcast;"
                    + " state={} alive={}", RimsCore.MOD_ID, id, RimsFlowFormat.stateLabel(state), alive);
            return new EliminationOutcome(EliminationOutcome.Kind.ELIMINATED_OFFLINE, id, alive);
        }
        boolean parked = effects.toSpectator(id);
        if (!parked) {
            LOGGER.warn("[RIMS] {} eliminated {} but could not park them in the arena;"
                    + " the participant is SPECTATOR and stays where they are", RimsCore.MOD_ID, id);
        }
        effects.announceElimination(RimsMatchFormat.eliminationBroadcast(id));
        LOGGER.info("[RIMS] {} eliminated {}: state={} alive={}", RimsCore.MOD_ID, id,
                RimsFlowFormat.stateLabel(state), alive);
        return new EliminationOutcome(EliminationOutcome.Kind.ELIMINATED, id, alive);
    }
}
