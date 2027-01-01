package io.github.shir0tak1na.rims.api.schedule;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Deterministic tick scheduler that replaces the legacy {@code #minecraft:tick} datapack chain.
 *
 * <p>The scheduler is pure Java: it knows nothing about Minecraft and never schedules itself. The
 * composition root calls {@link #advance()} once per server tick; the scheduler then runs every
 * periodic task that is due plus every one-shot task whose delay expired.</p>
 *
 * <h2>Determinism</h2>
 * <p>Inside one tick, periodic tasks run in ascending {@code (phaseOffset, id)} order regardless of
 * the registration order, and one-shot tasks run afterwards in scheduling order. The same task set
 * therefore always produces the same execution order.</p>
 *
 * <h2>Execution rules</h2>
 * <ul>
 *   <li>A periodic task with {@code interval} and {@code phaseOffset} runs on tick {@code t}
 *       exactly when {@code (t - phaseOffset) % interval == 0}.</li>
 *   <li>{@link #scheduleOnce(int, Runnable)} runs exactly once, {@code delayTicks} ticks after the
 *       tick the call was made in, and then removes itself. Because delays are {@code >= 1} and the
 *       due list of the running tick is drained in one pass, a task that schedules more work is
 *       always served on a later tick: one-shot tasks cannot re-enter the current tick.</li>
 *   <li>Any {@link Throwable} thrown by a task is caught, counted as a failure of that task,
 *       recorded in the returned {@link TickReport} and never interrupts the other tasks of the same
 *       tick. Failing tasks are not cancelled automatically.</li>
 * </ul>
 *
 * <h2>Limits</h2>
 * <p>At most {@value #MAX_PERIODIC_TASKS} periodic tasks and {@value #MAX_PENDING_ONCE_TASKS}
 * pending one-shot tasks are accepted; exceeding either limit raises an
 * {@link IllegalStateException}. Invalid arguments and ids that are still in use raise an
 * {@link IllegalArgumentException}.</p>
 *
 * <h2>Threading</h2>
 * <p>This class is <strong>not thread-safe</strong>: {@link #register}, {@link #scheduleOnce},
 * {@link TickHandle#cancel()} and {@link #advance()} must all be called from the server thread. It
 * keeps no static mutable state, so independent schedulers may coexist (one per test, for example).</p>
 */
public final class TickScheduler {
    /** Maximum number of periodic tasks this scheduler accepts. */
    public static final int MAX_PERIODIC_TASKS = 512;

    /** Maximum number of one-shot tasks that may be pending at the same time. */
    public static final int MAX_PENDING_ONCE_TASKS = 4096;

    private final Map<String, PeriodicTask> periodic = new LinkedHashMap<>();
    private final Map<Long, List<OnceTask>> onceByDueTick = new TreeMap<>();
    private List<PeriodicTask> orderedPeriodic = List.of();
    private boolean orderedDirty;
    private int pendingOnce;
    private long onceSequence;
    private long tick;
    private TickReport lastReport = new TickReport(0L, 0, 0, List.of());

    /** Creates an empty scheduler positioned before tick {@code 0}. */
    public TickScheduler() {
    }

    /**
     * Registers a periodic task.
     *
     * @param id non-blank task id, unique among the tasks that are still registered
     * @param intervalTicks period in ticks, {@code >= 1}
     * @param phaseOffset offset inside the period, {@code 0 <= phaseOffset < intervalTicks}
     * @param task work executed with a fresh {@link TickContext} on every due tick
     * @return handle that cancels the task
     * @throws IllegalArgumentException when an argument is invalid or the id is still in use
     * @throws IllegalStateException when {@value #MAX_PERIODIC_TASKS} tasks are already registered
     */
    public TickHandle register(String id, int intervalTicks, int phaseOffset, TickTask task) {
        if (id == null || id.isBlank()) {
            throw new IllegalArgumentException("tick task id must not be null or blank");
        }
        if (intervalTicks < 1) {
            throw new IllegalArgumentException("intervalTicks must be >= 1, got " + intervalTicks);
        }
        if (phaseOffset < 0 || phaseOffset >= intervalTicks) {
            throw new IllegalArgumentException(
                    "phaseOffset must be in [0, " + intervalTicks + "), got " + phaseOffset);
        }
        Objects.requireNonNull(task, "task");
        PeriodicTask existing = periodic.get(id);
        if (existing != null) {
            if (!existing.handle.isCancelled()) {
                throw new IllegalArgumentException("duplicate tick task id: " + id);
            }
            periodic.remove(id);
            orderedDirty = true;
        }
        if (periodic.size() >= MAX_PERIODIC_TASKS) {
            pruneCancelled();
            if (periodic.size() >= MAX_PERIODIC_TASKS) {
                throw new IllegalStateException(
                        "periodic tick task limit reached: " + MAX_PERIODIC_TASKS);
            }
        }
        TickHandle handle = new TickHandle(id);
        periodic.put(id, new PeriodicTask(id, intervalTicks, phaseOffset, task, handle));
        orderedDirty = true;
        return handle;
    }

    /**
     * Schedules a task that runs exactly once, {@code delayTicks} ticks after the current tick.
     *
     * @param delayTicks delay in ticks, {@code >= 1}; the earliest execution is therefore the next tick
     * @param task work executed once with a generated {@code once#N} task id
     * @return handle that cancels the pending task
     * @throws IllegalArgumentException when {@code delayTicks < 1}
     * @throws IllegalStateException when {@value #MAX_PENDING_ONCE_TASKS} one-shot tasks are pending
     */
    public TickHandle scheduleOnce(int delayTicks, Runnable task) {
        if (delayTicks < 1) {
            throw new IllegalArgumentException("delayTicks must be >= 1, got " + delayTicks);
        }
        Objects.requireNonNull(task, "task");
        if (pendingOnce >= MAX_PENDING_ONCE_TASKS) {
            pruneCancelled();
        }
        if (pendingOnce >= MAX_PENDING_ONCE_TASKS) {
            throw new IllegalStateException(
                    "pending one-shot tick task limit reached: " + MAX_PENDING_ONCE_TASKS);
        }
        long sequence = ++onceSequence;
        TickHandle handle = new TickHandle("once#" + sequence);
        long dueTick = tick + delayTicks;
        List<OnceTask> bucket = onceByDueTick.get(dueTick);
        if (bucket == null) {
            bucket = new ArrayList<>();
            onceByDueTick.put(dueTick, bucket);
        }
        bucket.add(new OnceTask(handle, task));
        pendingOnce++;
        return handle;
    }

    /**
     * Advances the scheduler by exactly one tick and runs everything that is due.
     *
     * <p>Periodic tasks run first, then the one-shot tasks whose due tick is the executed tick. Every
     * invocation is isolated, so one failure never hides the remaining work of the tick.</p>
     *
     * @return what ran, what failed and which tick was executed
     */
    public TickReport advance() {
        final long executingTick = tick;
        final List<String> failedTaskIds = new ArrayList<>(0);
        int executed = 0;
        int failures = 0;
        for (PeriodicTask entry : ordered()) {
            if (entry.handle.isCancelled()) {
                continue;
            }
            if (Math.floorMod(executingTick - (long) entry.phaseOffset, entry.intervalTicks) != 0) {
                continue;
            }
            executed++;
            entry.executions++;
            try {
                entry.task.run(new Context(executingTick, entry.id));
            } catch (Throwable ignored) {
                failures++;
                entry.failures++;
                failedTaskIds.add(entry.id);
            }
        }
        List<OnceTask> due = onceByDueTick.remove(executingTick);
        if (due != null) {
            pendingOnce -= due.size();
            for (OnceTask entry : due) {
                if (entry.handle.isCancelled()) {
                    continue;
                }
                executed++;
                try {
                    entry.task.run();
                } catch (Throwable ignored) {
                    failures++;
                    failedTaskIds.add(entry.handle.taskId());
                }
            }
        }
        tick = executingTick + 1;
        lastReport = new TickReport(executingTick, executed, failures, failedTaskIds);
        return lastReport;
    }

    /**
     * Current tick counter: {@code 0} before the first {@link #advance()}, incremented after every
     * advance. While a task runs, this is the tick being executed.
     */
    public long tick() {
        return tick;
    }

    /** Report of the most recent {@link #advance()}; an empty report of tick {@code 0} before the first one. */
    public TickReport lastReport() {
        return lastReport;
    }

    /** Snapshot of the registered periodic tasks, cancelled ones excluded, in registration order. */
    public List<TickTaskStatus> statuses() {
        List<TickTaskStatus> snapshot = new ArrayList<>(periodic.size());
        for (PeriodicTask entry : periodic.values()) {
            if (entry.handle.isCancelled()) {
                continue;
            }
            snapshot.add(new TickTaskStatus(entry.id, entry.intervalTicks, entry.phaseOffset,
                    entry.executions, entry.failures));
        }
        return List.copyOf(snapshot);
    }

    /** Number of periodic tasks that are still active. */
    public int periodicTaskCount() {
        int active = 0;
        for (PeriodicTask entry : periodic.values()) {
            if (!entry.handle.isCancelled()) {
                active++;
            }
        }
        return active;
    }

    /** Number of one-shot tasks that are still pending, cancelled ones excluded. */
    public int pendingOnceTaskCount() {
        int pending = 0;
        for (List<OnceTask> bucket : onceByDueTick.values()) {
            for (OnceTask entry : bucket) {
                if (!entry.handle.isCancelled()) {
                    pending++;
                }
            }
        }
        return pending;
    }

    /** Tasks sorted by {@code (phaseOffset, id)}, the deterministic intra-tick execution order. */
    private List<PeriodicTask> ordered() {
        if (orderedDirty) {
            List<PeriodicTask> sorted = new ArrayList<>(periodic.values());
            Comparator<PeriodicTask> order = Comparator.comparingInt(PeriodicTask::phaseOffset)
                    .thenComparing(PeriodicTask::id);
            sorted.sort(order);
            orderedPeriodic = List.copyOf(sorted);
            orderedDirty = false;
        }
        return orderedPeriodic;
    }

    /** Reclaims the slots of cancelled tasks; only called when a limit is reached. */
    private void pruneCancelled() {
        if (periodic.values().removeIf(entry -> entry.handle.isCancelled())) {
            orderedDirty = true;
        }
        for (Iterator<Map.Entry<Long, List<OnceTask>>> iterator = onceByDueTick.entrySet().iterator();
                iterator.hasNext();) {
            List<OnceTask> bucket = iterator.next().getValue();
            bucket.removeIf(entry -> entry.handle.isCancelled());
            if (bucket.isEmpty()) {
                iterator.remove();
            }
        }
        pendingOnce = countPendingOnce();
    }

    private int countPendingOnce() {
        int total = 0;
        for (List<OnceTask> bucket : onceByDueTick.values()) {
            total += bucket.size();
        }
        return total;
    }

    /** Mutable per-task state; only touched from the server thread inside {@link #advance()}. */
    private static final class PeriodicTask {
        private final String id;
        private final int intervalTicks;
        private final int phaseOffset;
        private final TickTask task;
        private final TickHandle handle;
        private long executions;
        private long failures;

        private PeriodicTask(String id, int intervalTicks, int phaseOffset, TickTask task,
                TickHandle handle) {
            this.id = id;
            this.intervalTicks = intervalTicks;
            this.phaseOffset = phaseOffset;
            this.task = task;
            this.handle = handle;
        }

        private String id() {
            return id;
        }

        private int phaseOffset() {
            return phaseOffset;
        }
    }

    /** A one-shot task plus the handle that can still cancel it. */
    private static final class OnceTask {
        private final TickHandle handle;
        private final Runnable task;

        private OnceTask(TickHandle handle, Runnable task) {
            this.handle = handle;
            this.task = task;
        }
    }

    /** Immutable per-invocation view handed to a {@link TickTask}. */
    private record Context(long tick, String taskId) implements TickContext {
    }
}
