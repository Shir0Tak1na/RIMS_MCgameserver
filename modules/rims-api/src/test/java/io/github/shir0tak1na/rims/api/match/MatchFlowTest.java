package io.github.shir0tak1na.rims.api.match;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

/**
 * Locks the legacy {@code pubb:game/flow} semantics: timer reset on a real transition, one alert
 * per state stay, the four thresholds, and the tick boundary right after a transition.
 */
class MatchFlowTest {
    @Test
    void startsIdleWithAZeroTimerAndCountsEveryTick() {
        MatchFlow flow = new MatchFlow();

        assertEquals(MatchState.IDLE, flow.state());
        assertEquals(0L, flow.timer());
        assertEquals(MatchState.IDLE, flow.lastState());

        for (int tick = 1; tick <= 10; tick++) {
            assertTrue(flow.tick().isEmpty(), "tick " + tick);
            assertEquals((long) tick, flow.timer());
        }
        assertEquals(MatchState.IDLE, flow.state());
    }

    @Test
    void enteringAStateZeroesTheTimerAndTheNextTickIsOne() {
        MatchFlow flow = new MatchFlow();
        flow.tick();
        flow.tick();
        assertEquals(2L, flow.timer());

        flow.setState(MatchState.RUNNING);

        assertEquals(MatchState.RUNNING, flow.state());
        assertEquals(0L, flow.timer(), "the transition itself leaves the timer at zero");
        assertEquals(MatchState.IDLE, flow.lastState(), "the previous state is kept until the next tick");

        flow.tick();
        assertEquals(1L, flow.timer(), "the first tick after the transition is 1, never 2");
        assertEquals(MatchState.RUNNING, flow.lastState(), "the tick records the state it observed");

        flow.tick();
        assertEquals(2L, flow.timer());
    }

    @Test
    void settingTheSameStateAgainDoesNotResetTheTimer() {
        MatchFlow flow = new MatchFlow();
        flow.setState(MatchState.RUNNING);
        for (int tick = 0; tick < 5; tick++) {
            flow.tick();
        }
        assertEquals(5L, flow.timer());

        flow.setState(MatchState.RUNNING);

        assertEquals(5L, flow.timer(), "state == last, so the legacy rule does not touch the timer");
        assertEquals(MatchState.RUNNING, flow.state());
        flow.tick();
        assertEquals(6L, flow.timer());
    }

    @Test
    void clearingAlertsOnceAtTwoHundredAndAgainAfterReentry() {
        MatchFlow flow = new MatchFlow();
        flow.setState(MatchState.CLEARING);

        List<MatchAlert> fired = new ArrayList<>();
        for (int tick = 1; tick <= 200; tick++) {
            List<MatchAlert> alerts = flow.tick();
            if (tick < 200) {
                assertTrue(alerts.isEmpty(), "no alert before the threshold, tick " + tick);
            } else {
                fired.addAll(alerts);
            }
        }
        assertEquals(1, fired.size());
        assertEquals(new MatchAlert(MatchState.CLEARING, 200L, "clearing-stuck", "清场超过 10 秒"),
                fired.get(0));

        for (int tick = 201; tick <= 400; tick++) {
            assertTrue(flow.tick().isEmpty(), "the alert of one stay fires exactly once, tick " + tick);
        }

        flow.setState(MatchState.BUILDING);
        flow.setState(MatchState.CLEARING);
        List<MatchAlert> second = new ArrayList<>();
        for (int tick = 1; tick <= 200; tick++) {
            List<MatchAlert> alerts = flow.tick();
            if (tick < 200) {
                assertTrue(alerts.isEmpty(), "re-armed stay, tick " + tick);
            } else {
                second.addAll(alerts);
            }
        }
        assertEquals(1, second.size(), "coming back to a state re-arms its alert");
        assertEquals("clearing-stuck", second.get(0).key());
    }

    @Test
    void buildingAlertsAtEighteenHundredTicks() {
        assertSingleAlert(MatchState.BUILDING, 1800L, "building-stuck", "建图超过 90 秒，可能卡住");
    }

    @Test
    void airdropAlertsAtFortyEightHundredTicks() {
        assertSingleAlert(MatchState.AIRDROP, 4800L, "airdrop-stuck", "空投超过 4 分钟");
    }

    @Test
    void runningAlertsAtTwelveThousandTicks() {
        assertSingleAlert(MatchState.RUNNING, 12000L, "running-stuck", "对局超过 10 分钟");
    }

    @Test
    void statesWithoutALegacyWatchdogNeverAlert() {
        long longestThreshold = MatchFlow.RUNNING_ALERT_TICKS + 200L;
        for (MatchState state : List.of(MatchState.IDLE, MatchState.FINAL, MatchState.SETTLE,
                MatchState.DEATHMATCH)) {
            MatchFlow flow = new MatchFlow();
            flow.setState(state);
            for (long tick = 1; tick <= longestThreshold; tick++) {
                assertTrue(flow.tick().isEmpty(), state + " tick " + tick);
            }
        }
    }

    @Test
    void rejectsANullTransition() {
        MatchFlow flow = new MatchFlow();
        assertThrows(NullPointerException.class, () -> flow.setState(null));
        assertEquals(MatchState.IDLE, flow.state());
        assertEquals(0L, flow.timer());
    }

    private static void assertSingleAlert(MatchState state, long threshold, String key, String message) {
        MatchFlow flow = new MatchFlow();
        flow.setState(state);
        for (long tick = 1; tick < threshold; tick++) {
            assertTrue(flow.tick().isEmpty(), state + " tick " + tick);
        }
        List<MatchAlert> alerts = flow.tick();
        assertEquals(List.of(new MatchAlert(state, threshold, key, message)), alerts);

        for (int tick = 0; tick < 100; tick++) {
            assertTrue(flow.tick().isEmpty(), state + " must not repeat after the threshold");
        }
    }
}
