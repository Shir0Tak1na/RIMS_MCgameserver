package io.github.shir0tak1na.rims.core;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import io.github.shir0tak1na.rims.api.match.MatchFlow;
import io.github.shir0tak1na.rims.api.match.MatchState;
import java.util.List;
import net.minecraft.world.BossEvent;
import org.junit.jupiter.api.Test;

/**
 * Locks the live state {@code /pubbhud} reports: a fresh bar is hidden with no members, and one
 * refresh applies the title, the colour, the fixed progress and the tick number. The player source
 * is empty here, so no {@code ServerPlayer} is needed and no client packet is sent; the player-set
 * rules themselves are pinned by {@link RimsHudFormatTest}.
 */
class RimsHudHostTest {
    @Test
    void freshBarIsHiddenWithNoMembersAndNoRefresh() {
        RimsHudHost hud = new RimsHudHost(new MatchFlow(), List::of);

        assertEquals("R.I.M.S. | 空闲", hud.title());
        assertEquals(BossEvent.BossBarColor.WHITE, hud.color());
        assertFalse(hud.visible());
        assertEquals(0, hud.memberCount());
        assertEquals(RimsHudFormat.BAR_PROGRESS, hud.progress());
        assertEquals(-1L, hud.lastRefreshTick());
    }

    @Test
    void idleRefreshKeepsTheBarHiddenAndAddsNobody() {
        RimsHudHost hud = new RimsHudHost(new MatchFlow(), List::of);

        hud.refresh(40L);

        assertEquals("R.I.M.S. | 空闲", hud.title());
        assertFalse(hud.visible());
        assertEquals(0, hud.memberCount());
        assertEquals(40L, hud.lastRefreshTick());
    }

    @Test
    void liveRefreshShowsTheTimerStateAndTheFixedProgress() {
        MatchFlow flow = new MatchFlow();
        flow.setState(MatchState.RUNNING);
        RimsHudHost hud = new RimsHudHost(flow, List::of);

        hud.refresh(10L);

        assertTrue(hud.visible());
        assertTrue(hud.title().startsWith("R.I.M.S. | 对局 | "));
        assertTrue(hud.title().endsWith("s"));
        assertEquals(BossEvent.BossBarColor.GREEN, hud.color());
        assertEquals(RimsHudFormat.BAR_PROGRESS, hud.progress());
        assertEquals(10L, hud.lastRefreshTick());
    }

    @Test
    void settlingAndGoingIdleAreAppliedOnTheNextRefresh() {
        MatchFlow flow = new MatchFlow();
        flow.setState(MatchState.RUNNING);
        RimsHudHost hud = new RimsHudHost(flow, List::of);
        hud.refresh(0L);

        flow.setState(MatchState.SETTLE);
        hud.refresh(10L);
        assertEquals(BossEvent.BossBarColor.WHITE, hud.color());
        assertTrue(hud.title().startsWith("R.I.M.S. | 结算 | "));
        assertTrue(hud.visible());

        flow.setState(MatchState.IDLE);
        hud.refresh(20L);
        assertEquals("R.I.M.S. | 空闲", hud.title());
        assertFalse(hud.visible());
        assertEquals(0, hud.memberCount());
        assertEquals(20L, hud.lastRefreshTick());
    }

    @Test
    void shutdownHidesTheBarAndForgetsTheRefresh() {
        MatchFlow flow = new MatchFlow();
        flow.setState(MatchState.FINAL);
        RimsHudHost hud = new RimsHudHost(flow, List::of);
        hud.refresh(10L);

        hud.shutdown();

        assertFalse(hud.visible());
        assertEquals(0, hud.memberCount());
        assertEquals(-1L, hud.lastRefreshTick());
    }
}
