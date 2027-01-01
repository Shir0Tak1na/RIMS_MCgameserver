package io.github.shir0tak1na.rims.api.match;

import java.util.Objects;

/**
 * One watchdog alert raised by {@link MatchFlow}, the Mod-side replacement for the legacy
 * {@code tellraw} of {@code pubb:game/flow}.
 *
 * <p>The legacy datapack printed a Chinese sentence when the {@code timer} objective of the current
 * state reached its threshold. The record keeps the machine-readable part of that event as well:</p>
 *
 * <ul>
 *   <li>{@code state} - the state whose threshold was reached</li>
 *   <li>{@code timer} - the tick count that triggered it (always the threshold of that state)</li>
 *   <li>{@code key} - stable identifier such as {@code clearing-stuck}, for logs and filters</li>
 *   <li>{@code message} - the user-facing sentence, kept close to the legacy wording</li>
 * </ul>
 *
 * <p>Immutable and Minecraft-free.</p>
 *
 * @param state state that reached its watchdog threshold
 * @param timer ticks spent in that state when the alert fired
 * @param key stable short key, for example {@code clearing-stuck}
 * @param message user-facing description of the condition
 */
public record MatchAlert(MatchState state, long timer, String key, String message) {
    /** Rejects null parts and negative tick counts, so a malformed alert never reaches a log line. */
    public MatchAlert {
        Objects.requireNonNull(state, "state");
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(message, "message");
        if (timer < 0L) {
            throw new IllegalArgumentException("timer must be >= 0, got " + timer);
        }
    }
}
