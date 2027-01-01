package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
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
    void mountsEveryLegacyChainOnceInLegacyOrder() {
        RimsTickHost host = RimsTickHost.withLegacyChains();

        assertEquals(16, RimsTickHost.CHAIN_IDS.size());
        assertEquals("rims:signup/heartbeat", RimsTickHost.CHAIN_IDS.get(0));
        assertEquals("rims:plan/tick", RimsTickHost.CHAIN_IDS.get(15));
        assertEquals(RimsTickHost.CHAIN_IDS,
                host.statuses().stream().map(TickTaskStatus::id).toList());
        for (TickTaskStatus status : host.statuses()) {
            int expectedInterval = RimsTickHost.HUD_CHAIN_ID.equals(status.id())
                    ? RimsTickHost.HUD_INTERVAL_TICKS
                    : 1;
            assertEquals(expectedInterval, status.intervalTicks(), status.id());
            assertEquals(0, status.phaseOffset(), status.id());
        }
    }

    @Test
    void hudChainIsRegisteredAtIntervalTenPhaseZero() {
        RimsTickHost host = RimsTickHost.withLegacyChains();

        TickTaskStatus hud = host.statuses().stream()
                .filter(status -> RimsTickHost.HUD_CHAIN_ID.equals(status.id()))
                .findFirst()
                .orElseThrow();

        assertEquals(10, RimsTickHost.HUD_INTERVAL_TICKS);
        assertEquals(10, hud.intervalTicks());
        assertEquals(0, hud.phaseOffset());
        long perTickChains = host.statuses().stream()
                .filter(status -> !RimsTickHost.HUD_CHAIN_ID.equals(status.id()))
                .filter(status -> status.intervalTicks() == 1 && status.phaseOffset() == 0)
                .count();
        assertEquals(15L, perTickChains);
    }

    @Test
    void firstServerTickRunsEveryChainOnce() {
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
    void hudChainRunsOnceEveryTenTicksWhileTheOtherChainsStayPerTick() {
        RimsTickHost host = RimsTickHost.withLegacyChains();

        for (int tick = 0; tick < 10; tick++) {
            host.advance();
        }

        assertEquals(1L, host.chainRuns(RimsTickHost.HUD_CHAIN_ID));
        assertEquals(10L, host.chainRuns(RimsTickHost.MATCH_FLOW_CHAIN_ID));

        host.advance();

        assertEquals(2L, host.chainRuns(RimsTickHost.HUD_CHAIN_ID));
        for (String chainId : RimsTickHost.CHAIN_IDS) {
            if (RimsTickHost.HUD_CHAIN_ID.equals(chainId)) {
                continue;
            }
            assertEquals(11L, host.chainRuns(chainId), chainId);
        }
    }

    @Test
    void mountedHudIsRefreshedOnTheHudChainOnly() {
        RimsTickHost host = RimsTickHost.withLegacyChains();
        assertTrue(host.hud().isEmpty());

        MatchFlow flow = host.matchFlow();
        flow.setState(MatchState.RUNNING);
        RimsHudHost hud = new RimsHudHost(flow, host.matchOffice().roster(), List::of);
        host.mountHud(hud);

        assertTrue(host.hud().isPresent());
        for (int tick = 0; tick < 20; tick++) {
            host.advance();
        }

        assertEquals(10L, hud.lastRefreshTick(), "one refresh every ten ticks");
        assertTrue(hud.visible());
        assertTrue(hud.title().startsWith("R.I.M.S. | 对局 | "));
        assertEquals(hud, host.unmountHud());
        assertTrue(host.hud().isEmpty());
        assertNull(host.unmountHud());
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
