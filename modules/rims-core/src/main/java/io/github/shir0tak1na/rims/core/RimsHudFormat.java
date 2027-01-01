package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.api.match.MatchState;
import java.util.Collection;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import net.minecraft.world.BossEvent;

/**
 * Presentation rules of the PUBB HUD (slice B), kept free of the running server so they can be
 * pinned by plain unit tests.
 *
 * <p>The frozen datapack drew the round status in a boss bar that was refreshed every ten ticks from
 * {@code pubb:hud/tick}. This slice reproduces that contract:</p>
 *
 * <ul>
 *   <li>the title is {@code R.I.M.S. | 对局 | 4.9s | 3/8}: the Chinese state name, the ticks spent in
 *       that state divided by twenty rounded to one decimal, and the legacy {@code alive} /
 *       {@code #match_players} counters; the idle state carries neither because no round is being
 *       played;</li>
 *   <li>the colour follows the state - clearing and building yellow, the airdrop blue, the running
 *       round green, final and deathmatch red, settle white;</li>
 *   <li>the progress stays at {@code 1.0}: this slice shows neither health nor zone, so the bar is a
 *       status line and never drains;</li>
 *   <li>the bar is hidden while idle and shown to every online player otherwise.</li>
 * </ul>
 *
 * <p>Only {@link #color(MatchState)} and {@link #statusLine} touch a Minecraft type, and only
 * {@link BossEvent.BossBarColor}, so the colour table stays compile-checked against the vanilla enum
 * while the wording is tested without a server.</p>
 */
final class RimsHudFormat {
    /** Shared prefix of every HUD title. */
    static final String TITLE_PREFIX = "R.I.M.S. | ";

    /** The bar is full and never moves in this slice: no health bar, no zone progress. */
    static final float BAR_PROGRESS = 1.0F;

    /** The legacy {@code timer} objective counted server ticks, twenty of them per second. */
    static final double TICKS_PER_SECOND = 20.0D;

    /** Legacy {@code rims_game} code to the Chinese name shown in the title. */
    private static final Map<MatchState, String> NAMES = Map.of(
            MatchState.IDLE, "空闲",
            MatchState.CLEARING, "清场",
            MatchState.BUILDING, "建图",
            MatchState.AIRDROP, "空投",
            MatchState.RUNNING, "对局",
            MatchState.FINAL, "终局",
            MatchState.SETTLE, "结算",
            MatchState.DEATHMATCH, "死斗");

    /** Colour per state: yellow for preparation, blue for the drop, green for play, red for the end. */
    private static final Map<MatchState, BossEvent.BossBarColor> COLORS = Map.of(
            MatchState.IDLE, BossEvent.BossBarColor.WHITE,
            MatchState.CLEARING, BossEvent.BossBarColor.YELLOW,
            MatchState.BUILDING, BossEvent.BossBarColor.YELLOW,
            MatchState.AIRDROP, BossEvent.BossBarColor.BLUE,
            MatchState.RUNNING, BossEvent.BossBarColor.GREEN,
            MatchState.FINAL, BossEvent.BossBarColor.RED,
            MatchState.SETTLE, BossEvent.BossBarColor.WHITE,
            MatchState.DEATHMATCH, BossEvent.BossBarColor.RED);

    private RimsHudFormat() {
    }

    /** Chinese name of one state, for example {@code 清场} for {@link MatchState#CLEARING}. */
    static String stateName(MatchState state) {
        return NAMES.get(Objects.requireNonNull(state, "state"));
    }

    /** Legacy {@code timer} rendered as seconds with exactly one decimal, for example {@code 12.3}. */
    static String seconds(long timer) {
        return String.format(Locale.ROOT, "%.1f", timer / TICKS_PER_SECOND);
    }

    /**
     * The full boss-bar title: {@code R.I.M.S. | 对局 | 4.9s | 3/8} while a round is active and
     * {@code R.I.M.S. | 空闲} while the flow is idle.
     *
     * <p>The trailing {@code alive/players} segment reports the legacy {@code alive} and
     * {@code #match_players} objectives, so an operator sees the round size and how many participants
     * are left without running {@code /pubbgame status}.</p>
     *
     * @param state state the flow is in
     * @param timer ticks spent in that state
     * @param alive participants still alive, the legacy {@code alive}
     * @param players registered participants, the legacy {@code #match_players}
     */
    static String title(MatchState state, long timer, int alive, int players) {
        String name = stateName(state);
        if (!visible(state)) {
            return TITLE_PREFIX + name;
        }
        return TITLE_PREFIX + name + " | " + seconds(timer) + "s | " + alive + "/" + players;
    }

    /** Boss-bar colour of one state. */
    static BossEvent.BossBarColor color(MatchState state) {
        return COLORS.get(Objects.requireNonNull(state, "state"));
    }

    /** The bar is only shown while a round exists: {@link MatchState#IDLE} hides it. */
    static boolean visible(MatchState state) {
        return Objects.requireNonNull(state, "state") != MatchState.IDLE;
    }

    /**
     * Target membership of the bar: every online player while a round is active, nobody while the
     * flow is idle. The player type is generic so the rule is unit-testable without a
     * {@code ServerPlayer}.
     */
    static <P> Set<P> members(MatchState state, Collection<P> online) {
        return visible(state) ? Set.copyOf(online) : Set.of();
    }

    /**
     * One-line {@code /pubbhud} diagnostic. A negative {@code lastRefreshTick} means the bar has not
     * been refreshed since the server started, which is printed as {@code never}.
     */
    static String statusLine(String title, BossEvent.BossBarColor color, boolean visible, int members,
            long lastRefreshTick) {
        String refreshed = lastRefreshTick < 0L ? "never" : Long.toString(lastRefreshTick);
        return "[RIMS] pubbhud: title=" + title + " color=" + color.name() + " visible=" + visible
                + " members=" + members + " lastRefreshTick=" + refreshed;
    }

    /** {@code /pubbhud} answer while no server has started, so no bar exists. */
    static String notMountedLine() {
        return "[RIMS] pubbhud: HUD 未挂载（服务器尚未完成 SERVER_STARTED）";
    }
}
