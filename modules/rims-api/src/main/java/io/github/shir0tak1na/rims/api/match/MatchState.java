package io.github.shir0tak1na.rims.api.match;

import java.util.Optional;

/**
 * PUBB match state, one constant per legacy {@code rims_game} objective code.
 *
 * <p>The frozen datapack stored the phase of a round in the {@code rims_game} objective and
 * compared it with {@code state} / {@code last} in {@code pubb:game/flow}. The codes are part of
 * that shipped contract, so they are pinned here and never renumbered:</p>
 *
 * <ul>
 *   <li>{@code 0} {@link #IDLE} - no round is being played</li>
 *   <li>{@code 1} {@link #CLEARING} - the arena is cleared</li>
 *   <li>{@code 2} {@link #BUILDING} - the map is generated</li>
 *   <li>{@code 3} {@link #AIRDROP} - crates are dropped</li>
 *   <li>{@code 4} {@link #RUNNING} - the round is being played</li>
 *   <li>{@code 5} {@link #FINAL} - the round is decided</li>
 *   <li>{@code 6} {@link #SETTLE} - results are written</li>
 *   <li>{@code 7} {@link #DEATHMATCH} - sudden death</li>
 * </ul>
 *
 * <p>This type is pure Java: it must not import Minecraft, because it lives in {@code rims-api}
 * and is exercised by plain JUnit tests.</p>
 */
public enum MatchState {
    /** {@code rims_game = 0}: no round is being played. */
    IDLE(0),
    /** {@code rims_game = 1}: the arena is being cleared. */
    CLEARING(1),
    /** {@code rims_game = 2}: the map is being generated. */
    BUILDING(2),
    /** {@code rims_game = 3}: crates are being dropped. */
    AIRDROP(3),
    /** {@code rims_game = 4}: the round is running. */
    RUNNING(4),
    /** {@code rims_game = 5}: the round is decided. */
    FINAL(5),
    /** {@code rims_game = 6}: results are being settled. */
    SETTLE(6),
    /** {@code rims_game = 7}: sudden death. */
    DEATHMATCH(7);

    private final int code;

    MatchState(int code) {
        this.code = code;
    }

    /** Legacy {@code rims_game} objective value of this state. */
    public int code() {
        return code;
    }

    /**
     * Resolves a legacy {@code rims_game} objective value.
     *
     * @param code objective value; only {@code 0..7} are defined
     * @return the matching state, or an empty optional for any other value
     */
    public static Optional<MatchState> fromCode(int code) {
        for (MatchState state : values()) {
            if (state.code == code) {
                return Optional.of(state);
            }
        }
        return Optional.empty();
    }
}
