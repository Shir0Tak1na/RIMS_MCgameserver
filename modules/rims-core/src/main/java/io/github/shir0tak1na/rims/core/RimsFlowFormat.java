package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.api.match.MatchAlert;
import io.github.shir0tak1na.rims.api.match.MatchState;
import java.util.Optional;

/**
 * Pure formatting of the {@code /pubbflow} diagnostics and of the match-flow log line, split out so
 * the operator-visible wording is locked by a plain unit test instead of a Minecraft command
 * invocation.
 *
 * <p>Every method returns one complete chat line including the {@code [RIMS] } prefix; the command
 * sends them verbatim.</p>
 */
final class RimsFlowFormat {
    private static final String PREFIX = "[RIMS] ";

    private RimsFlowFormat() {
    }

    /** State with its legacy objective code, for example {@code CLEARING(1)}. */
    static String stateLabel(MatchState state) {
        return state.name() + "(" + state.code() + ")";
    }

    /** Status line of {@code /pubbflow}: current state, timer and the legacy {@code last} value. */
    static String statusLine(MatchState state, long timer, MatchState lastState) {
        return PREFIX + "match flow: state=" + stateLabel(state) + " timer=" + timer
                + " lastState=" + stateLabel(lastState);
    }

    /** Second line of {@code /pubbflow}: the most recent alert, or {@code none} since the last start. */
    static String alertLine(Optional<MatchAlert> lastAlert) {
        if (lastAlert == null || lastAlert.isEmpty()) {
            return PREFIX + "  last alert: none";
        }
        MatchAlert alert = lastAlert.get();
        return PREFIX + "  last alert: key=" + alert.key() + " state=" + stateLabel(alert.state())
                + " timer=" + alert.timer() + " message=" + alert.message();
    }

    /** Feedback of {@code /pubbflow set <code>} when the state did change and the timer was reset. */
    static String setStateChanged(MatchState previous, MatchState next) {
        return PREFIX + "match flow state: " + stateLabel(previous) + " -> " + stateLabel(next)
                + "; timer 已重置";
    }

    /** Feedback of {@code /pubbflow set <code>} when the same state was requested and nothing reset. */
    static String setStateUnchanged(MatchState state, long timer) {
        return PREFIX + "match flow state unchanged: " + stateLabel(state) + "; timer 保持 " + timer
                + "（同一状态不重置）";
    }

    /** Log line emitted for every alert the tick chain raises. */
    static String alertLogLine(MatchAlert alert) {
        return PREFIX + "match flow alert: key=" + alert.key() + " state=" + stateLabel(alert.state())
                + " timer=" + alert.timer();
    }
}
