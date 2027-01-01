package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.shir0tak1na.rims.api.match.MatchAlert;
import io.github.shir0tak1na.rims.api.match.MatchState;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Locks the operator-visible /pubbflow wording without invoking a Minecraft command. */
class RimsFlowFormatTest {
    @Test
    void statusLinePinsStateCodeTimerAndLastState() {
        assertEquals("[RIMS] match flow: state=CLEARING(1) timer=200 lastState=IDLE(0)",
                RimsFlowFormat.statusLine(MatchState.CLEARING, 200L, MatchState.IDLE));
        assertEquals("[RIMS] match flow: state=IDLE(0) timer=0 lastState=IDLE(0)",
                RimsFlowFormat.statusLine(MatchState.IDLE, 0L, MatchState.IDLE));
    }

    @Test
    void alertLinePinsTheLastAlertOrNone() {
        assertEquals("[RIMS]   last alert: none", RimsFlowFormat.alertLine(Optional.empty()));
        assertEquals("[RIMS]   last alert: key=clearing-stuck state=CLEARING(1) timer=200"
                + " message=清场超过 10 秒", RimsFlowFormat.alertLine(Optional.of(
                        new MatchAlert(MatchState.CLEARING, 200L, "clearing-stuck", "清场超过 10 秒"))));
    }

    @Test
    void setFeedbackPinsTheResetOnlyForARealTransition() {
        assertEquals("[RIMS] match flow state: IDLE(0) -> RUNNING(4); timer 已重置",
                RimsFlowFormat.setStateChanged(MatchState.IDLE, MatchState.RUNNING));
        assertEquals("[RIMS] match flow state unchanged: RUNNING(4); timer 保持 200（同一状态不重置）",
                RimsFlowFormat.setStateUnchanged(MatchState.RUNNING, 200L));
    }

    @Test
    void alertLogLinePinsKeyStateAndTimer() {
        assertEquals("[RIMS] match flow alert: key=building-stuck state=BUILDING(2) timer=1800",
                RimsFlowFormat.alertLogLine(
                        new MatchAlert(MatchState.BUILDING, 1800L, "building-stuck", "建图超过 90 秒，可能卡住")));
    }
}
