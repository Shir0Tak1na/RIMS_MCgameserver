package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.api.schedule.TickTaskStatus;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Pure formatting of the {@code /rimsticks} diagnostics, split out so the operator-visible wording
 * is locked by a plain unit test instead of a Minecraft command invocation.
 *
 * <p>Every method returns complete chat lines including the {@code [RIMS] } prefix; the command
 * sends them verbatim.</p>
 */
final class RimsTickFormat {
    private static final String PREFIX = "[RIMS] ";

    private RimsTickFormat() {
    }

    /** Help line of {@code /rimsticks}. */
    static String helpLine() {
        return PREFIX + "/rimsticks list - every-tick chain tasks with id, interval, phase, runs and failures";
    }

    /** Header of {@code /rimsticks list}: scheduler tick, mounted task count and pending one-shot count. */
    static String listHeader(long tick, int tasks, int pendingOnce) {
        return PREFIX + "Tick chains: tick " + tick + ", tasks " + tasks
                + ", pending once " + pendingOnce;
    }

    /** One task of {@code /rimsticks list}, in registration order. */
    static String listTask(TickTaskStatus status) {
        return PREFIX + "  " + status.id() + " interval " + status.intervalTicks()
                + " phase " + status.phaseOffset() + " runs " + status.executions()
                + " failures " + status.failures();
    }

    /** Every task of {@code /rimsticks list}, in the order the caller passes them. */
    static List<String> listTasks(List<TickTaskStatus> statuses) {
        List<String> lines = new ArrayList<>(statuses.size());
        for (TickTaskStatus status : statuses) {
            lines.add(listTask(status));
        }
        return Collections.unmodifiableList(lines);
    }
}
