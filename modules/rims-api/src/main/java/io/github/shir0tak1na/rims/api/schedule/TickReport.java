package io.github.shir0tak1na.rims.api.schedule;

import java.util.List;

/**
 * Outcome of a single {@link TickScheduler#advance()}.
 *
 * @param tick the tick that was executed, {@code 0} for the first advance
 * @param executed invocations attempted during that tick, failed invocations included
 * @param failures invocations that threw, one per failed task
 * @param failedTaskIds ids of the failed tasks in execution order, one entry per failure
 */
public record TickReport(long tick, int executed, int failures, List<String> failedTaskIds) {
    public TickReport {
        failedTaskIds = List.copyOf(failedTaskIds);
    }

    /** True when at least one task threw during this tick. */
    public boolean failed() {
        return failures > 0;
    }
}
