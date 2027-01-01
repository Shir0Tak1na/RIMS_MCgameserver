package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.shir0tak1na.rims.api.match.MatchState;
import java.util.List;
import java.util.Set;
import net.minecraft.world.BossEvent;
import org.junit.jupiter.api.Test;

/** Locks the PUBB HUD wording, colours and membership rules without a server or a real boss bar. */
class RimsHudFormatTest {
    @Test
    void titlePinsTheChineseStateNameTheTimerAndTheRosterCounts() {
        assertEquals("R.I.M.S. | 清场 | 12.3s | 1/2",
                RimsHudFormat.title(MatchState.CLEARING, 246L, 1, 2));
        assertEquals("R.I.M.S. | 建图 | 90.0s | 0/0",
                RimsHudFormat.title(MatchState.BUILDING, 1800L, 0, 0));
        assertEquals("R.I.M.S. | 对局 | 0.0s | 3/8",
                RimsHudFormat.title(MatchState.RUNNING, 0L, 3, 8));
        assertEquals("R.I.M.S. | 死斗 | 4.0s | 2/2",
                RimsHudFormat.title(MatchState.DEATHMATCH, 80L, 2, 2));
    }

    @Test
    void idleTitleCarriesNoTimerAndNoCounts() {
        assertEquals("R.I.M.S. | 空闲", RimsHudFormat.title(MatchState.IDLE, 0L, 0, 0));
        assertEquals("R.I.M.S. | 空闲", RimsHudFormat.title(MatchState.IDLE, 456L, 3, 8));
    }

    @Test
    void everyLegacyCodeHasItsChineseName() {
        assertEquals("空闲", RimsHudFormat.stateName(MatchState.IDLE));
        assertEquals("清场", RimsHudFormat.stateName(MatchState.CLEARING));
        assertEquals("建图", RimsHudFormat.stateName(MatchState.BUILDING));
        assertEquals("空投", RimsHudFormat.stateName(MatchState.AIRDROP));
        assertEquals("对局", RimsHudFormat.stateName(MatchState.RUNNING));
        assertEquals("终局", RimsHudFormat.stateName(MatchState.FINAL));
        assertEquals("结算", RimsHudFormat.stateName(MatchState.SETTLE));
        assertEquals("死斗", RimsHudFormat.stateName(MatchState.DEATHMATCH));
    }

    @Test
    void timerIsRenderedAsSecondsWithExactlyOneDecimal() {
        assertEquals("0.0", RimsHudFormat.seconds(0L));
        assertEquals("0.1", RimsHudFormat.seconds(2L));
        assertEquals("1.0", RimsHudFormat.seconds(20L));
        assertEquals("1.5", RimsHudFormat.seconds(30L));
        assertEquals("10.0", RimsHudFormat.seconds(200L));
        assertEquals("12.3", RimsHudFormat.seconds(246L));
        assertEquals("600.0", RimsHudFormat.seconds(12000L));
    }

    @Test
    void colourFollowsTheStateAndTheBarIsAlwaysFull() {
        assertEquals(BossEvent.BossBarColor.YELLOW, RimsHudFormat.color(MatchState.CLEARING));
        assertEquals(BossEvent.BossBarColor.YELLOW, RimsHudFormat.color(MatchState.BUILDING));
        assertEquals(BossEvent.BossBarColor.BLUE, RimsHudFormat.color(MatchState.AIRDROP));
        assertEquals(BossEvent.BossBarColor.GREEN, RimsHudFormat.color(MatchState.RUNNING));
        assertEquals(BossEvent.BossBarColor.RED, RimsHudFormat.color(MatchState.FINAL));
        assertEquals(BossEvent.BossBarColor.RED, RimsHudFormat.color(MatchState.DEATHMATCH));
        assertEquals(BossEvent.BossBarColor.WHITE, RimsHudFormat.color(MatchState.SETTLE));
        assertEquals(BossEvent.BossBarColor.WHITE, RimsHudFormat.color(MatchState.IDLE));
        assertEquals(1.0F, RimsHudFormat.BAR_PROGRESS);
    }

    @Test
    void idleIsHiddenAndEveryLiveStateIsVisible() {
        for (MatchState state : MatchState.values()) {
            assertEquals(state != MatchState.IDLE, RimsHudFormat.visible(state), state.name());
        }
        assertFalse(RimsHudFormat.visible(MatchState.IDLE));
        assertTrue(RimsHudFormat.visible(MatchState.CLEARING));
    }

    @Test
    void membershipIsEveryOnlinePlayerWhileLiveAndEmptyWhileIdle() {
        assertTrue(RimsHudFormat.members(MatchState.IDLE, List.of("alice", "bob")).isEmpty());
        assertEquals(Set.of("alice", "bob"),
                RimsHudFormat.members(MatchState.RUNNING, List.of("alice", "bob")));
        assertEquals(Set.of("alice"), RimsHudFormat.members(MatchState.AIRDROP, List.of("alice")));
        assertEquals(Set.of(), RimsHudFormat.members(MatchState.FINAL, List.of()));
    }

    @Test
    void statusLinePinsEveryDiagnosticField() {
        assertEquals("[RIMS] pubbhud: title=R.I.M.S. | 清场 | 12.3s | 1/2 color=YELLOW visible=true"
                + " members=2 lastRefreshTick=240",
                RimsHudFormat.statusLine("R.I.M.S. | 清场 | 12.3s | 1/2", BossEvent.BossBarColor.YELLOW,
                        true, 2, 240L));
        assertEquals("[RIMS] pubbhud: title=R.I.M.S. | 空闲 color=WHITE visible=false members=0"
                + " lastRefreshTick=never",
                RimsHudFormat.statusLine(RimsHudFormat.title(MatchState.IDLE, 0L, 0, 0),
                        BossEvent.BossBarColor.WHITE, false, 0, -1L));
        assertEquals("[RIMS] pubbhud: HUD 未挂载（服务器尚未完成 SERVER_STARTED）",
                RimsHudFormat.notMountedLine());
    }
}
