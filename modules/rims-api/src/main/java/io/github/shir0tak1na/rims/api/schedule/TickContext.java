package io.github.shir0tak1na.rims.api.schedule;

/**
 * Read-only facts about the tick that is currently invoking a {@link TickTask}.
 *
 * <p>One instance is created per invocation and stays valid only for the duration of
 * {@link TickTask#run(TickContext)}; implementations must not retain it.</p>
 */
public interface TickContext {
    /** Tick being executed; {@code 0} is the first tick of a fresh scheduler. */
    long tick();

    /** Id of the running task: the registered id, or the generated {@code once#N} id of a one-shot task. */
    String taskId();
}
