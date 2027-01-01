package io.github.shir0tak1na.rims.api.schedule;

import java.util.Objects;

/**
 * Cancellation handle returned by {@link TickScheduler#register} and
 * {@link TickScheduler#scheduleOnce}.
 *
 * <p>The handle does not own execution state; it only carries the cancel flag the scheduler checks
 * before every invocation. Cancelling is idempotent and stops the task from running again, but it
 * keeps the failure and execution counters of the task readable until the scheduler reclaims the
 * slot.</p>
 */
public final class TickHandle {
    private final String taskId;
    private boolean cancelled;

    TickHandle(String taskId) {
        this.taskId = Objects.requireNonNull(taskId, "taskId");
    }

    /** Id of the task: the registered id, or the generated {@code once#N} id of a one-shot task. */
    public String taskId() {
        return taskId;
    }

    /** Stops the task from running again; calling this more than once has no additional effect. */
    public void cancel() {
        cancelled = true;
    }

    /** True once {@link #cancel()} has been called. */
    public boolean isCancelled() {
        return cancelled;
    }

    @Override
    public String toString() {
        return "TickHandle[" + taskId + (cancelled ? ", cancelled" : "") + "]";
    }
}
