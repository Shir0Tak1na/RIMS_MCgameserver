package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.shir0tak1na.rims.api.schedule.TickTaskStatus;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Locks the operator-visible /rimsticks wording without invoking a Minecraft command. */
class RimsTickFormatTest {
    @Test
    void helpLinePinsTheSubcommand() {
        assertEquals("[RIMS] /rimsticks list - every-tick chain tasks with id, interval, phase, runs"
                + " and failures", RimsTickFormat.helpLine());
    }

    @Test
    void listHeaderPinsTickTaskAndPendingCounts() {
        assertEquals("[RIMS] Tick chains: tick 400, tasks 16, pending once 0",
                RimsTickFormat.listHeader(400L, 16, 0));
        assertEquals("[RIMS] Tick chains: tick 0, tasks 0, pending once 3",
                RimsTickFormat.listHeader(0L, 0, 3));
    }

    @Test
    void listTaskPinsIdIntervalPhaseRunsAndFailures() {
        assertEquals("[RIMS]   pubb:zone/tick interval 1 phase 0 runs 400 failures 2",
                RimsTickFormat.listTask(new TickTaskStatus("pubb:zone/tick", 1, 0, 400L, 2L)));
        assertEquals("[RIMS]   rims:plan/tick interval 20 phase 7 runs 0 failures 0",
                RimsTickFormat.listTask(new TickTaskStatus("rims:plan/tick", 20, 7, 0L, 0L)));
    }

    @Test
    void listTasksKeepsTheRegistrationOrderItIsGiven() {
        assertEquals(List.of(
                "[RIMS]   trace:tick interval 5 phase 2 runs 3 failures 1",
                "[RIMS]   bridge:tick interval 1 phase 0 runs 7 failures 0"),
                RimsTickFormat.listTasks(List.of(
                        new TickTaskStatus("trace:tick", 5, 2, 3L, 1L),
                        new TickTaskStatus("bridge:tick", 1, 0, 7L, 0L))));
    }
}
