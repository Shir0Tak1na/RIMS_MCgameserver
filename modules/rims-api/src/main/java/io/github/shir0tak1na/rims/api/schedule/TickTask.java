package io.github.shir0tak1na.rims.api.schedule;

/**
 * One unit of periodic or delayed work driven by {@link TickScheduler#advance()}.
 *
 * <p>The scheduler isolates failures: every {@link Throwable} thrown by
 * {@link #run(TickContext)} is caught, counted as a failure of this task, reported in the matching
 * {@link TickReport} and never interrupts the other tasks of the same tick. A failing task is not
 * cancelled automatically; the owner decides whether to {@link TickHandle#cancel() cancel} it.</p>
 */
@FunctionalInterface
public interface TickTask {
    /** Runs one invocation of this task; {@code context} is only valid for the duration of the call. */
    void run(TickContext context);
}
