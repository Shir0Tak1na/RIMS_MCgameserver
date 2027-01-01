package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.shir0tak1na.rims.api.schedule.TickReport;
import io.github.shir0tak1na.rims.api.schedule.TickTaskStatus;
import java.util.List;
import org.junit.jupiter.api.Test;

/** Locks the mount-point skeleton: the legacy tick chain ids, their order and one run per tick. */
class RimsTickHostTest {
    @Test
    void mountsEveryLegacyChainOncePerTickInLegacyOrder() {
        RimsTickHost host = RimsTickHost.withLegacyChains();

        assertEquals(16, RimsTickHost.CHAIN_IDS.size());
        assertEquals("rims:signup/heartbeat", RimsTickHost.CHAIN_IDS.get(0));
        assertEquals("rims:plan/tick", RimsTickHost.CHAIN_IDS.get(15));
        assertEquals(RimsTickHost.CHAIN_IDS,
                host.statuses().stream().map(TickTaskStatus::id).toList());
        for (TickTaskStatus status : host.statuses()) {
            assertEquals(1, status.intervalTicks());
            assertEquals(0, status.phaseOffset());
        }
    }

    @Test
    void everyChainRunsExactlyOncePerServerTick() {
        RimsTickHost host = RimsTickHost.withLegacyChains();

        TickReport report = host.advance();

        assertEquals(0L, report.tick());
        assertEquals(16, report.executed());
        assertEquals(0, report.failures());
        assertEquals(1L, host.tick());
        for (String chainId : RimsTickHost.CHAIN_IDS) {
            assertEquals(1L, host.chainRuns(chainId), chainId);
        }
    }

    @Test
    void heartbeatWindowDoesNotChangeScheduling() {
        RimsTickHost host = RimsTickHost.withLegacyChains();

        for (int index = 0; index < RimsTickHost.HEARTBEAT_INTERVAL_TICKS + 1; index++) {
            host.advance();
        }

        assertEquals(201L, host.tick());
        assertEquals(200L, host.lastReport().tick());
        assertEquals(201L, host.chainRuns("pubb:tick"));
        assertEquals(0, host.pendingOnceTasks());
        assertEquals(16, host.scheduler().statuses().size());
    }
}
