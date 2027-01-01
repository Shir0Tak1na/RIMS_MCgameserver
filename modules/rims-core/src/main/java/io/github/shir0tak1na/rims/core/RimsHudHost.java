package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.api.match.MatchFlow;
import io.github.shir0tak1na.rims.api.match.MatchRosterView;
import io.github.shir0tak1na.rims.api.match.MatchState;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent;

/**
 * Owns the PUBB boss bar and keeps it in sync with the {@link MatchFlow} it displays.
 *
 * <p>The bar is created once per server run in {@code SERVER_STARTED} and refreshed from the
 * {@code pubb:hud/tick} chain, which the tick host schedules at interval {@code 10} and phase
 * {@code 0} - the cadence of the legacy datapack HUD. Every refresh is idempotent: it rewrites the
 * title only when the text changed, recolours only when the state changed, pins the progress at
 * {@code 1.0} and reconciles the member set with the players that are online right now.</p>
 *
 * <h2>Membership</h2>
 * <p>Members are reconciled here instead of through {@code ServerPlayConnectionEvents.JOIN} /
 * {@code DISCONNECT}: the refresh already runs twice a second, and deriving the member set from
 * {@code PlayerList#getPlayers()} makes join, leave, kick and the end of a round one single code
 * path that cannot leak a stale listener or a player that logged out mid-round. The worst case is
 * one refresh period of lag (five hundred milliseconds) between a join and the bar appearing.</p>
 *
 * <h2>Threading</h2>
 * <p>Server thread only: the bar sends packets when it is mutated, and both the tick chain and
 * {@code /pubbhud} run on that thread.</p>
 */
final class RimsHudHost {
    private final MatchFlow flow;
    private final MatchRosterView roster;
    private final Supplier<List<ServerPlayer>> onlinePlayers;
    private final ServerBossEvent bar;
    private long lastRefreshTick = -1L;

    /**
     * Creates the bar for one server run, hidden with no members, showing the state the flow is in.
     *
     * @param flow the state machine to display; server thread only
     * @param roster the roster's read-only view, whose survivor and participant counts the title reports
     * @param onlinePlayers source of the players online right now, normally the player list
     */
    RimsHudHost(MatchFlow flow, MatchRosterView roster, Supplier<List<ServerPlayer>> onlinePlayers) {
        this.flow = Objects.requireNonNull(flow, "flow");
        this.roster = Objects.requireNonNull(roster, "roster");
        this.onlinePlayers = Objects.requireNonNull(onlinePlayers, "onlinePlayers");
        MatchState state = flow.state();
        this.bar = new ServerBossEvent(UUID.randomUUID(),
                Component.literal(RimsHudFormat.title(state, flow.timer(), roster.aliveCount(),
                        roster.matchPlayers())),
                RimsHudFormat.color(state), BossEvent.BossBarOverlay.PROGRESS);
        this.bar.setProgress(RimsHudFormat.BAR_PROGRESS);
        this.bar.setVisible(false);
    }

    /**
     * Pushes the current flow state to the bar: title, colour, progress, members and visibility.
     *
     * @param tick server tick of this refresh, reported by {@code /pubbhud}
     */
    void refresh(long tick) {
        MatchState state = flow.state();
        String title = RimsHudFormat.title(state, flow.timer(), roster.aliveCount(), roster.matchPlayers());
        if (!bar.getName().getString().equals(title)) {
            bar.setName(Component.literal(title));
        }
        BossEvent.BossBarColor color = RimsHudFormat.color(state);
        if (bar.getColor() != color) {
            bar.setColor(color);
        }
        if (bar.getProgress() != RimsHudFormat.BAR_PROGRESS) {
            bar.setProgress(RimsHudFormat.BAR_PROGRESS);
        }
        reconcileMembers(RimsHudFormat.members(state, onlinePlayers.get()));
        boolean visible = RimsHudFormat.visible(state);
        if (bar.isVisible() != visible) {
            bar.setVisible(visible);
        }
        lastRefreshTick = tick;
    }

    private void reconcileMembers(Set<ServerPlayer> target) {
        // Copy first: removePlayer mutates the collection this loop is reading.
        for (ServerPlayer member : new ArrayList<>(bar.getPlayers())) {
            if (!target.contains(member)) {
                bar.removePlayer(member);
            }
        }
        for (ServerPlayer player : target) {
            if (!bar.getPlayers().contains(player)) {
                bar.addPlayer(player);
            }
        }
    }

    /**
     * Drops every viewer and hides the bar; called from {@code SERVER_STOPPING} so a reloaded server
     * never starts with a stale bar from the previous run.
     */
    void shutdown() {
        bar.removeAllPlayers();
        bar.setVisible(false);
        lastRefreshTick = -1L;
    }

    /** Current title text of the bar, exactly as the clients render it. */
    String title() {
        return bar.getName().getString();
    }

    /** Current colour of the bar. */
    BossEvent.BossBarColor color() {
        return bar.getColor();
    }

    /** Whether clients currently see the bar. */
    boolean visible() {
        return bar.isVisible();
    }

    /** Fixed progress of the bar; always {@link RimsHudFormat#BAR_PROGRESS} in this slice. */
    float progress() {
        return bar.getProgress();
    }

    /** Number of players the bar is broadcast to. */
    int memberCount() {
        return bar.getPlayers().size();
    }

    /** Server tick of the most recent {@link #refresh(long)}, or {@code -1} when it never ran. */
    long lastRefreshTick() {
        return lastRefreshTick;
    }
}
