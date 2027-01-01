package io.github.shir0tak1na.rims.api.schedule;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Locks the pure-Java tick scheduler contract: determinism, one-shot delays, cancellation and limits. */
class TickSchedulerTest {
    private static void advance(TickScheduler scheduler, int ticks) {
        for (int index = 0; index < ticks; index++) {
            scheduler.advance();
        }
    }

    @Test
    void periodicTasksRunOnTheirPhaseAndInterval() {
        TickScheduler scheduler = new TickScheduler();
        List<Long> phaseZero = new ArrayList<>();
        List<Long> phaseTwo = new ArrayList<>();
        scheduler.register("period-5", 5, 0, context -> phaseZero.add(context.tick()));
        scheduler.register("period-5-offset-2", 5, 2, context -> phaseTwo.add(context.tick()));

        advance(scheduler, 13);

        assertEquals(List.of(0L, 5L, 10L), phaseZero);
        assertEquals(List.of(2L, 7L, 12L), phaseTwo);
        assertEquals(13L, scheduler.tick());
    }

    @Test
    void tasksRunInPhaseThenIdOrderWithinEveryTick() {
        TickScheduler scheduler = new TickScheduler();
        List<String> ran = new ArrayList<>();
        // phase 2 of a 4-tick period and phase 0 of a 2-tick period coincide on tick 2: the phase 0
        // tasks must run first, and among them the ids must decide the order, not the registration.
        scheduler.register("every-four-offset-two", 4, 2, context -> ran.add(context.taskId()));
        scheduler.register("bravo", 2, 0, context -> ran.add(context.taskId()));
        scheduler.register("alpha", 2, 0, context -> ran.add(context.taskId()));

        advance(scheduler, 3);

        assertEquals(List.of("alpha", "bravo", "alpha", "bravo", "every-four-offset-two"), ran);
    }

    @Test
    void scheduledOnceTaskRunsExactlyOnceOnItsDueTick() {
        TickScheduler scheduler = new TickScheduler();
        List<Long> ranAt = new ArrayList<>();
        scheduler.scheduleOnce(3, () -> ranAt.add(scheduler.tick()));

        advance(scheduler, 6);

        assertEquals(List.of(3L), ranAt);
        assertEquals(0, scheduler.pendingOnceTaskCount());
    }

    @Test
    void oneShotTaskScheduledInsideATaskWaitsForALaterTick() {
        TickScheduler scheduler = new TickScheduler();
        List<String> ran = new ArrayList<>();
        scheduler.scheduleOnce(1, () -> {
            ran.add("first@" + scheduler.tick());
            scheduler.scheduleOnce(1, () -> ran.add("second@" + scheduler.tick()));
        });

        advance(scheduler, 3);

        assertEquals(List.of("first@1", "second@2"), ran);
    }

    @Test
    void oneShotTasksRunAfterThePeriodicTasksOfTheSameTick() {
        TickScheduler scheduler = new TickScheduler();
        List<String> ran = new ArrayList<>();
        scheduler.scheduleOnce(1, () -> ran.add("once"));
        scheduler.register("periodic", 1, 0, context -> ran.add("periodic"));

        scheduler.advance();
        assertEquals(List.of("periodic"), ran);

        scheduler.advance();
        assertEquals(List.of("periodic", "periodic", "once"), ran);
    }

    @Test
    void cancelledPeriodicTaskStopsRunning() {
        TickScheduler scheduler = new TickScheduler();
        List<Long> ran = new ArrayList<>();
        TickHandle handle = scheduler.register("cancel-me", 1, 0, context -> ran.add(context.tick()));
        advance(scheduler, 2);

        handle.cancel();

        assertTrue(handle.isCancelled());
        advance(scheduler, 3);
        assertEquals(List.of(0L, 1L), ran);
        assertEquals(List.of(), scheduler.statuses());
        assertEquals(0, scheduler.periodicTaskCount());
    }

    @Test
    void cancelledOneShotTaskNeverRuns() {
        TickScheduler scheduler = new TickScheduler();
        List<String> ran = new ArrayList<>();
        TickHandle handle = scheduler.scheduleOnce(2, () -> ran.add("never"));

        handle.cancel();
        advance(scheduler, 3);

        assertTrue(handle.isCancelled());
        assertEquals(List.of(), ran);
        assertEquals(0, scheduler.pendingOnceTaskCount());
    }

    @Test
    void throwingTaskIsReportedAndDoesNotStopLaterTasks() {
        TickScheduler scheduler = new TickScheduler();
        List<String> ran = new ArrayList<>();
        scheduler.register("boom", 1, 0, context -> {
            throw new IllegalStateException("boom");
        });
        scheduler.register("survivor", 1, 0, context -> ran.add(context.taskId()));

        TickReport report = scheduler.advance();

        assertEquals(0L, report.tick());
        assertEquals(2, report.executed());
        assertEquals(1, report.failures());
        assertEquals(List.of("boom"), report.failedTaskIds());
        assertTrue(report.failed());
        assertEquals(List.of("survivor"), ran);
        assertEquals(report, scheduler.lastReport());

        // A failing task is not cancelled automatically: it is still registered and fails again.
        TickReport next = scheduler.advance();
        assertEquals(1, next.failures());
        assertEquals(List.of("boom"), next.failedTaskIds());
        List<TickTaskStatus> statuses = scheduler.statuses();
        assertEquals(2, statuses.size());
        assertEquals(2L, statuses.get(0).executions());
        assertEquals(2L, statuses.get(0).failures());
        assertEquals(0L, statuses.get(1).failures());
    }

    @Test
    void errorsAreIsolatedFromTheRestOfTheTick() {
        TickScheduler scheduler = new TickScheduler();
        List<String> ran = new ArrayList<>();
        scheduler.register("broken", 1, 0, context -> {
            throw new AssertionError("broken");
        });
        scheduler.register("healthy", 1, 0, context -> ran.add(context.taskId()));

        TickReport report = scheduler.advance();

        assertEquals(1, report.failures());
        assertEquals(List.of("broken"), report.failedTaskIds());
        assertEquals(List.of("healthy"), ran);
    }

    @Test
    void thePeriodicTaskLimitIsEnforced() {
        TickScheduler scheduler = new TickScheduler();
        for (int index = 0; index < TickScheduler.MAX_PERIODIC_TASKS; index++) {
            scheduler.register("task-" + index, 1, 0, context -> {
            });
        }
        assertEquals(TickScheduler.MAX_PERIODIC_TASKS, scheduler.statuses().size());

        assertThrows(IllegalStateException.class,
                () -> scheduler.register("task-overflow", 1, 0, context -> {
                }));
    }

    @Test
    void thePendingOneShotLimitIsEnforced() {
        TickScheduler scheduler = new TickScheduler();
        for (int index = 0; index < TickScheduler.MAX_PENDING_ONCE_TASKS; index++) {
            scheduler.scheduleOnce(10, () -> {
            });
        }

        assertThrows(IllegalStateException.class, () -> scheduler.scheduleOnce(10, () -> {
        }));
    }

    @Test
    void duplicateIdsAndInvalidArgumentsAreRejected() {
        TickScheduler scheduler = new TickScheduler();
        scheduler.register("duplicate", 2, 0, context -> {
        });

        assertThrows(IllegalArgumentException.class,
                () -> scheduler.register("duplicate", 2, 0, context -> {
                }));
        assertThrows(IllegalArgumentException.class,
                () -> scheduler.register(null, 1, 0, context -> {
                }));
        assertThrows(IllegalArgumentException.class,
                () -> scheduler.register("", 1, 0, context -> {
                }));
        assertThrows(IllegalArgumentException.class,
                () -> scheduler.register("   ", 1, 0, context -> {
                }));
        assertThrows(IllegalArgumentException.class,
                () -> scheduler.register("interval-zero", 0, 0, context -> {
                }));
        assertThrows(IllegalArgumentException.class,
                () -> scheduler.register("phase-out-of-range", 5, 5, context -> {
                }));
        assertThrows(IllegalArgumentException.class,
                () -> scheduler.register("negative-phase", 5, -1, context -> {
                }));
        assertThrows(IllegalArgumentException.class, () -> scheduler.scheduleOnce(0, () -> {
        }));
    }

    @Test
    void aCancelledIdCanBeRegisteredAgain() {
        TickScheduler scheduler = new TickScheduler();
        TickHandle first = scheduler.register("reusable", 1, 0, context -> {
        });
        first.cancel();

        TickHandle second = scheduler.register("reusable", 2, 1, context -> {
        });

        assertFalse(second.isCancelled());
        assertEquals(List.of(new TickTaskStatus("reusable", 2, 1, 0L, 0L)), scheduler.statuses());
    }

    @Test
    void tickCounterStartsAtZeroAndAdvancesAfterEachTick() {
        TickScheduler scheduler = new TickScheduler();

        assertEquals(0L, scheduler.tick());
        assertEquals(0L, scheduler.advance().tick());
        assertEquals(1L, scheduler.tick());
        assertEquals(1L, scheduler.advance().tick());
        assertEquals(2L, scheduler.tick());
    }

    @Test
    void executionCountsAreAccuratePerTask() {
        TickScheduler scheduler = new TickScheduler();
        scheduler.register("even", 2, 0, context -> {
        });

        advance(scheduler, 5);

        assertEquals(List.of(new TickTaskStatus("even", 2, 0, 3L, 0L)), scheduler.statuses());
        assertEquals(1, scheduler.lastReport().executed());
        assertEquals(4L, scheduler.lastReport().tick());
    }

    @Test
    void statusesKeepRegistrationOrderInsteadOfExecutionOrder() {
        TickScheduler scheduler = new TickScheduler();
        scheduler.register("zeta", 4, 0, context -> {
        });
        scheduler.register("alpha", 4, 2, context -> {
        });

        assertEquals(List.of("zeta", "alpha"),
                scheduler.statuses().stream().map(TickTaskStatus::id).toList());
    }
}
