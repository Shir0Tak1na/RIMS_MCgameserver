package io.github.shir0tak1na.rims.spike.prep;

import static org.junit.jupiter.api.Assertions.*;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.Test;

class TickBudgetPreparationTest {
    @Test void rejectsInvalidConstruction() {
        assertThrows(IllegalArgumentException.class, () -> new TickBudgetPreparation(" ", 1, 1, -1));
        assertThrows(IllegalArgumentException.class, () -> new TickBudgetPreparation("t", 0, 1, -1));
        assertThrows(IllegalArgumentException.class, () -> new TickBudgetPreparation("t", 1, 0, -1));
        assertThrows(IllegalArgumentException.class, () -> new TickBudgetPreparation("t", 5, 1, 5));
        assertThrows(IllegalArgumentException.class, () -> new TickBudgetPreparation("t", 5, 1, -2));
    }

    @Test void honorsBudgetAndCompletesExactlyOnce() {
        TickBudgetPreparation t = new TickBudgetPreparation("a", 10, 3, -1);
        assertEquals(TickBudgetPreparation.State.READY, t.state());
        assertEquals(new TickBudgetPreparation.Progress(TickBudgetPreparation.State.RUNNING, 3, 10, 3), t.advanceOneTick());
        assertEquals(3, t.advanceOneTick().appliedThisTick());
        assertEquals(3, t.advanceOneTick().appliedThisTick());
        var last = t.advanceOneTick(); assertEquals(TickBudgetPreparation.State.COMPLETED, last.state()); assertEquals(1, last.appliedThisTick()); assertEquals(10, last.completed());
        assertEquals(4, t.ticks()); assertEquals(3, t.maxAppliedInTick());
        assertEquals(0, t.advanceOneTick().appliedThisTick()); assertFalse(t.cancel()); assertFalse(t.fail("x")); assertEquals(10, t.completed());
    }

    @Test void cancelStopsImmediatelyIncludingDuringPartialTick() {
        TickBudgetPreparation t = new TickBudgetPreparation("c", 20, 4, -1);
        t.advanceOneTick(); assertTrue(t.cancel()); assertEquals(TickBudgetPreparation.State.CANCELLED, t.state());
        var p = t.advanceOneTick(); assertEquals(4, p.completed()); assertEquals(0, p.appliedThisTick()); assertEquals(1, t.ticks()); assertFalse(t.cancel());
        TickBudgetPreparation ready = new TickBudgetPreparation("r", 2, 1, -1); assertTrue(ready.cancel()); assertEquals(TickBudgetPreparation.State.CANCELLED, ready.advanceOneTick().state());
    }

    @Test void injectedFailureStopsBeforeFailedUnitAndPreservesAppliedCount() {
        TickBudgetPreparation t = new TickBudgetPreparation("f", 10, 3, 5);
        assertEquals(3, t.advanceOneTick().appliedThisTick());
        var failed = t.advanceOneTick(); assertEquals(TickBudgetPreparation.State.FAILED, failed.state()); assertEquals(2, failed.appliedThisTick()); assertEquals(5, failed.completed());
        assertEquals("INJECTED_FAILURE_AT_UNIT_5", t.failureCode()); assertEquals(0, t.advanceOneTick().appliedThisTick()); assertEquals(5, t.completed()); assertFalse(t.cancel());
    }

    @Test void injectedFailureAtBoundaryOccursOnNextTickWithZeroApplied() {
        TickBudgetPreparation t = new TickBudgetPreparation("b", 8, 3, 3);
        assertEquals(TickBudgetPreparation.State.RUNNING, t.advanceOneTick().state());
        var failed = t.advanceOneTick(); assertEquals(TickBudgetPreparation.State.FAILED, failed.state()); assertEquals(0, failed.appliedThisTick()); assertEquals(3, failed.completed());
    }

    @Test void externalFailureWithoutProgressAndBudgetLargerThanTotal() {
        TickBudgetPreparation external = new TickBudgetPreparation("e", 5, 2, -1);
        assertTrue(external.fail("IO_FAILED")); assertEquals(TickBudgetPreparation.State.FAILED, external.state()); assertEquals("IO_FAILED", external.failureCode()); assertEquals(0, external.completed()); assertEquals(0, external.ticks());
        TickBudgetPreparation hugeBudget = new TickBudgetPreparation("h", 5, 64, -1);
        var p = hugeBudget.advanceOneTick(); assertEquals(TickBudgetPreparation.State.COMPLETED, p.state()); assertEquals(5, p.appliedThisTick()); assertEquals(5, hugeBudget.maxAppliedInTick());
    }

    @Test void guardAcceptsOwnerRejectsOtherThreadAndRecordsCounts() throws Exception {
        ThreadAffinityGuard g = ThreadAffinityGuard.captureCurrent();
        g.requireOwner("owner_callback"); assertEquals(1, g.checks()); assertEquals(0, g.violations()); assertEquals(Thread.currentThread().getName(), g.ownerThreadName());
        AtomicReference<Throwable> error = new AtomicReference<>(); CountDownLatch done = new CountDownLatch(1);
        Thread worker = new Thread(() -> { try { g.requireOwner("worker_attempt"); } catch (Throwable t) { error.set(t); } finally { done.countDown(); } }, "RIMS014-test-worker");
        worker.start(); assertTrue(done.await(5, TimeUnit.SECONDS));
        assertTrue(error.get() instanceof IllegalStateException); assertTrue(error.get().getMessage().startsWith("THREAD_AFFINITY_VIOLATION operation=worker_attempt owner="));
        assertEquals(2, g.checks()); assertEquals(1, g.violations());
    }
}
