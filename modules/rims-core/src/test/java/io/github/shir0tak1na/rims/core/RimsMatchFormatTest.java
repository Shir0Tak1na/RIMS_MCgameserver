package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;

import io.github.shir0tak1na.rims.api.match.MatchRoster;
import io.github.shir0tak1na.rims.api.match.MatchState;
import java.util.Optional;
import org.junit.jupiter.api.Test;

/** Locks the operator-visible /pubbgame wording without invoking a Minecraft command. */
class RimsMatchFormatTest {
    @Test
    void statusLinePinsStateTimerCountsEliminationsAndTheLastOutcome() {
        assertEquals("[RIMS] pubbgame status: state=RUNNING(4) timer=200 players=2 alive=1"
                + " eliminated=1 recent=bob last=VICTORY winner=alice",
                RimsMatchFormat.statusLine(MatchState.RUNNING, 200L, 2, 1, 1, Optional.of("bob"),
                        Optional.of(new RimsMatchOffice.Result(MatchRoster.Outcome.VICTORY, "alice"))));
        assertEquals("[RIMS] pubbgame status: state=IDLE(0) timer=0 players=0 alive=0"
                + " eliminated=0 recent=none last=none",
                RimsMatchFormat.statusLine(MatchState.IDLE, 0L, 0, 0, 0, Optional.empty(),
                        Optional.empty()));
        assertEquals("[RIMS] pubbgame status: state=SETTLE(6) timer=0 players=3 alive=0"
                + " eliminated=3 recent=carol last=DRAW",
                RimsMatchFormat.statusLine(MatchState.SETTLE, 0L, 3, 0, 3, Optional.of("carol"),
                        Optional.of(new RimsMatchOffice.Result(MatchRoster.Outcome.DRAW, null))));
    }

    @Test
    void recentEliminationLabelPinsTheNoneFallback() {
        assertEquals("none", RimsMatchFormat.recentLabel(Optional.empty()));
        assertEquals("none", RimsMatchFormat.recentLabel(null));
        assertEquals("bob", RimsMatchFormat.recentLabel(Optional.of("bob")));
    }

    @Test
    void eliminationBroadcastKeepsTheLegacyPubbPrefix() {
        assertEquals("[PUBB] bob 被淘汰", RimsMatchFormat.eliminationBroadcast("bob"));
    }

    @Test
    void outcomeLabelPinsTheThreePossibleLastValues() {
        assertEquals("none", RimsMatchFormat.outcomeLabel(Optional.empty()));
        assertEquals("VICTORY winner=alice", RimsMatchFormat.outcomeLabel(Optional.of(
                new RimsMatchOffice.Result(MatchRoster.Outcome.VICTORY, "alice"))));
        assertEquals("DRAW", RimsMatchFormat.outcomeLabel(Optional.of(
                new RimsMatchOffice.Result(MatchRoster.Outcome.DRAW, null))));
    }

    @Test
    void joinAndLeaveFeedbackPinTheRosterSize() {
        assertEquals("[RIMS] 已加入对局：alice；当前参赛 2 人", RimsMatchFormat.joined("alice", 2));
        assertEquals("[RIMS] 已退出对局：alice；当前参赛 1 人", RimsMatchFormat.left("alice", 1));
        assertEquals("[RIMS] 你不在参赛名单中：alice；当前参赛 1 人",
                RimsMatchFormat.notInRoster("alice", 1));
    }

    @Test
    void inRoundLeaveFeedbackSaysTheLeaveIsAnElimination() {
        assertEquals("[RIMS] 赛中退出视为淘汰：alice；存活 1 人",
                RimsMatchFormat.leftAsEliminated("alice", 1));
        assertEquals("[RIMS] 你已被淘汰，无需重复退出：alice；存活 1 人",
                RimsMatchFormat.alreadyEliminated("alice", 1));
    }

    /** A refused {@code go} names the participants the ready check could not prepare. */
    @Test
    void aRefusedGoNamesTheUnpreparedParticipants() {
        assertEquals("[RIMS] 开局就绪检查未通过，没有进入对局：bob,carol"
                + "（离线或未能送入 arena；已把已送入的参与者送回原状态）",
                RimsMatchFormat.readyCheckFailed("bob,carol"));
    }

    /** A refused join names the phases that still accept a sign-up, a rejected elimination does not. */
    @Test
    void rejectedJoinFeedbackNamesThePhaseAndTheReason() {
        assertEquals("[RIMS] 对局已经开始（RUNNING(4)），只有 IDLE / AIRDROP 阶段可以报名；请等待下一局",
                RimsMatchFormat.joinClosed(MatchState.RUNNING));
        assertEquals("[RIMS] 你已被本局淘汰，不能重新报名：alice；存活 1 人",
                RimsMatchFormat.joinEliminated("alice", 1));
        assertEquals("[RIMS] 你的进场前状态尚未恢复（PARTIAL），暂时不能加入：alice；请稍后重试，或让管理员执行 /pubbgame stop",
                RimsMatchFormat.joinRestorePending("alice", RimsArenaRestore.Outcome.PARTIAL));
    }

    @Test
    void transitionFeedbackPinsTheLegacyStateCodes() {
        assertEquals("[RIMS] 对局开始：IDLE(0) -> AIRDROP(3)",
                RimsMatchFormat.transitioned("对局开始", MatchState.IDLE, MatchState.AIRDROP));
        assertEquals("[RIMS] 进入对局：AIRDROP(3) -> RUNNING(4)",
                RimsMatchFormat.transitioned("进入对局", MatchState.AIRDROP, MatchState.RUNNING));
        assertEquals("[RIMS] 对局已停止：参赛名单清空 3 人；state=IDLE(0)", RimsMatchFormat.stopped(3));
    }

    @Test
    void rejectionsPinTheReasonAndThePermissionHint() {
        assertEquals("[RIMS] 无法开始对局：当前 state=RUNNING(4)，只有 IDLE 可以开始新对局",
                RimsMatchFormat.startRejected("当前 state=RUNNING(4)，只有 IDLE 可以开始新对局"));
        assertEquals("[RIMS] 无法进入对局：当前 state=SETTLE(6)，只有 IDLE 或 AIRDROP 可以进入对局",
                RimsMatchFormat.runningRejected(
                        "当前 state=SETTLE(6)，只有 IDLE 或 AIRDROP 可以进入对局"));
        assertEquals("[RIMS] /pubbgame start requires gamemaster command permission (op level 2).",
                RimsMatchFormat.permissionDenied("start"));
        assertEquals("[RIMS] /pubbgame join 与 /pubbgame leave 只能由玩家执行。",
                RimsMatchFormat.notPlayer());
    }

    @Test
    void eliminateFeedbackPinsTheSurvivorCount() {
        assertEquals("[RIMS] 已淘汰 bob；存活 1 人", RimsMatchFormat.eliminated("bob", 1));
        assertEquals("[RIMS] 无法淘汰 bob：不在参赛名单中或已被淘汰",
                RimsMatchFormat.eliminateRejected("bob"));
        assertEquals("[RIMS] 已淘汰 bob（离线，仅更新名单）；存活 1 人",
                RimsMatchFormat.eliminatedOffline("bob", 1));
    }

    @Test
    void outcomeLogLinePinsTheDecidedRound() {
        assertEquals("[RIMS] match decided: VICTORY winner=alice; state=SETTLE(6)",
                RimsMatchFormat.outcomeLogLine(
                        new RimsMatchOffice.Result(MatchRoster.Outcome.VICTORY, "alice")));
        assertEquals("[RIMS] match decided: DRAW; state=SETTLE(6)",
                RimsMatchFormat.outcomeLogLine(
                        new RimsMatchOffice.Result(MatchRoster.Outcome.DRAW, null)));
    }

    @Test
    void arenaResetLinePinsTheLastResetCountersAndTheTick() {
        assertEquals("[RIMS] pubbgame arenaReset=none", RimsMatchFormat.arenaResetLine(null));
        assertEquals("[RIMS] pubbgame arenaReset=3/12 @tick=4200",
                RimsMatchFormat.arenaResetLine(new ResetReport(3, 12, 4200L)));
        assertEquals("[RIMS] pubbgame arenaReset=0/0 @tick=0",
                RimsMatchFormat.arenaResetLine(new ResetReport(0, 0, 0L)));
    }

    @Test
    void arenaStatusLinePinsTheLoadedStateAndTheArenaPlayerCount() {
        assertEquals("[RIMS] pubbgame arena: arena=loaded arenaPlayers=0",
                RimsMatchFormat.arenaStatusLine(true, 0));
        assertEquals("[RIMS] pubbgame arena: arena=missing arenaPlayers=3",
                RimsMatchFormat.arenaStatusLine(false, 3));
    }
}
