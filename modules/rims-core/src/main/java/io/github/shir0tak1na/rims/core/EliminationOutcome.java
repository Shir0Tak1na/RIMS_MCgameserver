package io.github.shir0tak1na.rims.core;

import java.util.Objects;

/**
 * Result of one elimination attempt through the shared {@link RimsEliminationChain}.
 *
 * <p>The four kinds are exactly the four answers a caller has to render differently: the
 * participant was eliminated with the full side effects, they were eliminated while offline (roster
 * only, no spectator switch and no announcement), they were already eliminated before the call, or
 * they are not in the round at all. A repeated call is idempotent and returns
 * {@link Kind#ALREADY_ELIMINATED} without touching the roster, the broadcast or the survivor
 * count.</p>
 *
 * @param kind what the attempt did
 * @param id participant id the attempt was about
 * @param alive survivors left after the attempt, the legacy {@code alive} counter
 */
record EliminationOutcome(Kind kind, String id, int alive) {
    /** What one elimination attempt did. */
    enum Kind {
        /** The roster dropped the participant and the spectator switch, teleport and broadcast ran. */
        ELIMINATED,
        /** The roster dropped the participant while offline: no spectator switch, no broadcast. */
        ELIMINATED_OFFLINE,
        /** The participant was already eliminated; nothing changed and nothing was announced. */
        ALREADY_ELIMINATED,
        /** The id is not registered in the round's roster; nothing changed. */
        NOT_PARTICIPANT
    }

    EliminationOutcome {
        Objects.requireNonNull(kind, "kind");
        Objects.requireNonNull(id, "id");
        if (alive < 0) {
            throw new IllegalArgumentException("survivors must not be negative, got " + alive);
        }
    }

    /** Whether this call is the one that eliminated the participant, online or offline. */
    boolean eliminated() {
        return kind == Kind.ELIMINATED || kind == Kind.ELIMINATED_OFFLINE;
    }

    /** Whether the roster lost one survivor because of this call. */
    boolean rosterChanged() {
        return eliminated();
    }
}
