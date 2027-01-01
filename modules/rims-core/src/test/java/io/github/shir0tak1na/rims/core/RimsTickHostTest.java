package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.shir0tak1na.rims.api.match.MatchAlert;
import io.github.shir0tak1na.rims.api.match.MatchFlow;
import io.github.shir0tak1na.rims.api.match.MatchState;
import io.github.shir0tak1na.rims.api.schedule.TickReport;
import io.github.shir0tak1na.rims.api.schedule.TickTaskStatus;
import java.util.List;
import java.util.Optional;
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

    @Test
    void matchFlowChainAdvancesTheStateMachineOncePerTick() {
        RimsTickHost host = RimsTickHost.withLegacyChains();

        assertEquals(MatchState.IDLE, host.matchFlow().state());
        assertEquals(0L, host.matchFlow().timer());
        assertEquals(Optional.empty(), host.lastMatchAlert());

        for (int tick = 0; tick < 5; tick++) {
            host.advance();
        }

        assertEquals(5L, host.matchFlow().timer());
        assertEquals(5L, host.chainRuns(RimsTickHost.MATCH_FLOW_CHAIN_ID),
                "one flow tick per server tick");
        assertEquals(Optional.empty(), host.lastMatchAlert());
    }

    @Test
    void matchFlowChainRemembersTheThresholdAlertForTheCommand() {
        RimsTickHost host = RimsTickHost.withLegacyChains();
        MatchFlow flow = host.matchFlow();
        flow.setState(MatchState.CLEARING);

        for (long tick = 1; tick < MatchFlow.CLEARING_ALERT_TICKS; tick++) {
            host.advance();
            assertEquals(Optional.empty(), host.lastMatchAlert(), "tick " + tick);
        }

        host.advance();

        Optional<MatchAlert> alert = host.lastMatchAlert();
        assertTrue(alert.isPresent());
        assertEquals(new MatchAlert(MatchState.CLEARING, 200L, "clearing-stuck", "清场超过 10 秒"),
                alert.get());
        assertEquals("[RIMS] match flow alert: key=clearing-stuck state=CLEARING(1) timer=200",
                RimsFlowFormat.alertLogLine(alert.get()));
        assertEquals(200L, flow.timer());
    }
}
