package io.github.shir0tak1na.rims.api.schedule;

/**
 * Immutable snapshot of one registered periodic task, used by operator diagnostics such as
 * {@code /rimsticks list}.
 *
 * @param id registered id
 * @param intervalTicks execution period in ticks, always {@code >= 1}
 * @param phaseOffset offset inside the period, always {@code 0 <= phaseOffset < intervalTicks}
 * @param executions invocations attempted so far, failed invocations included
 * @param failures invocations that threw so far
 */
public record TickTaskStatus(String id, int intervalTicks, int phaseOffset, long executions, long failures) {
}
