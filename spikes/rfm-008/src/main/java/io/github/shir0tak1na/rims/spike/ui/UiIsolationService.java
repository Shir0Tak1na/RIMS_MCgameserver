package io.github.shir0tak1na.rims.spike.ui;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundClearTitlesPacket;
import net.minecraft.network.protocol.game.ClientboundSetActionBarTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetDisplayObjectivePacket;
import net.minecraft.network.protocol.game.ClientboundSetScorePacket;
import net.minecraft.network.protocol.game.ClientboundSetSubtitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundTabListPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitleTextPacket;
import net.minecraft.network.protocol.game.ClientboundSetTitlesAnimationPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.ServerScoreboard;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.BossEvent.BossBarColor;
import net.minecraft.world.BossEvent.BossBarOverlay;
import net.minecraft.world.scores.DisplaySlot;
import net.minecraft.world.scores.Objective;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.scores.ScoreAccess;
import net.minecraft.world.scores.ScoreHolder;
import net.minecraft.world.scores.Scoreboard;
import net.minecraft.world.scores.criteria.ObjectiveCriteria;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Server-thread diagnostic UI leases. Deliberately small: this is a scope experiment, not a production UI service. */
public final class UiIsolationService {
    public static final String GLOBAL_OBJECTIVE = "rimsui_global";
    public static final String SHARED_TEAM = "rimsui_shared";
    private static final Logger LOGGER = LoggerFactory.getLogger("rims-rfm008");
    private final Map<UUID, Lease> leases = new HashMap<>();

    private static final class Lease {
        final String label;
        final String objectiveName;
        final ServerBossEvent bossBar;
        Lease(String label, String objectiveName, ServerBossEvent bossBar) {
            this.label = label; this.objectiveName = objectiveName; this.bossBar = bossBar;
        }
    }

    public String labelFor(ServerPlayer player) { return player.getScoreboardName().toUpperCase(java.util.Locale.ROOT); }
    public String objectiveNameFor(ServerPlayer player) { return "rimsui_" + player.getUUID().toString().substring(0, 8); }

    /** Per-viewer transport candidates: each packet/event below is addressed to exactly this player. */
    public void apply(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        String label = labelFor(player);
        clearFor(player);
        ServerScoreboard sb = server.getScoreboard();

        player.connection.send(new ClientboundSetActionBarTextPacket(Component.literal("RIMS-UI " + label + " | ACTIONBAR")));
        player.connection.send(new ClientboundSetTitlesAnimationPacket(5, 100, 10));
        player.connection.send(new ClientboundSetSubtitleTextPacket(Component.literal("RIMS-UI " + label + " | SUBTITLE")));
        player.connection.send(new ClientboundSetTitleTextPacket(Component.literal("RIMS-UI " + label + " | TITLE")));
        player.connection.send(new ClientboundTabListPacket(Component.literal("RIMS-UI " + label + " | TAB HEADER"), Component.literal("RIMS-UI " + label + " | TAB FOOTER")));

        ServerBossEvent bar = new ServerBossEvent(UUID.randomUUID(), Component.literal("RIMS-UI " + label + " | BOSS BAR"), BossBarColor.BLUE, BossBarOverlay.PROGRESS);
        bar.setProgress(0.75f);
        bar.addPlayer(player);

        String objectiveName = objectiveNameFor(player);
        Objective old = sb.getObjective(objectiveName);
        if (old != null) sb.removeObjective(old);
        Objective objective = sb.addObjective(objectiveName, ObjectiveCriteria.DUMMY, Component.literal("RIMS-UI " + label + " | SIDEBAR"), ObjectiveCriteria.RenderType.INTEGER, false, null);
        sidebarLine(sb, objective, "rimsui_player", 3, "player " + player.getScoreboardName());
        sidebarLine(sb, objective, "rimsui_instance", 2, "instance " + label);
        sidebarLine(sb, objective, "rimsui_transport", 1, "directed sidebar");
        player.connection.send(new ClientboundSetDisplayObjectivePacket(DisplaySlot.SIDEBAR, objective));

        leases.put(player.getUUID(), new Lease(label, objectiveName, bar));
        LOGGER.info("RIMS_UI apply player={} label={} channels=[actionbar,title,subtitle,tab,bossbarId={},directedSidebar={}] scope=per_viewer", player.getScoreboardName(), label, bar.getId(), objectiveName);
    }

    private static void sidebarLine(Scoreboard sb, Objective objective, String owner, int value, String display) {
        ScoreAccess score = sb.getOrCreatePlayerScore(ScoreHolder.forNameOnly(owner), objective);
        score.set(value);
        score.display(Component.literal(display));
    }

    /** Clears only the calling player's directed UI and its owned objective/boss bar. */
    public void clearFor(ServerPlayer player) {
        MinecraftServer server = player.level().getServer();
        Lease lease = leases.remove(player.getUUID());
        player.connection.send(new ClientboundSetActionBarTextPacket(Component.empty()));
        player.connection.send(new ClientboundClearTitlesPacket(true));
        player.connection.send(new ClientboundTabListPacket(Component.empty(), Component.empty()));
        player.connection.send(new ClientboundSetDisplayObjectivePacket(DisplaySlot.SIDEBAR, null));
        if (lease != null) {
            lease.bossBar.removePlayer(player);
            Objective objective = server.getScoreboard().getObjective(lease.objectiveName);
            if (objective != null) server.getScoreboard().removeObjective(objective);
            LOGGER.info("RIMS_UI clear player={} label={} channels=[actionbar,title,subtitle,tab,bossbar,directedSidebar]", player.getScoreboardName(), lease.label);
        } else {
            LOGGER.info("RIMS_UI clear player={} lease=none transport-clears-sent", player.getScoreboardName());
        }
    }

    /** Server-authored system chat sent only to this player's connection; no shared chat state is mutated. */
    public void sendDirectedChat(ServerPlayer player) {
        String label = labelFor(player);
        player.sendSystemMessage(Component.literal("RIMS-CHAT " + label + " | directed"), false);
        LOGGER.info("RIMS_UI chat_directed player={} label={} delivery=own_connection_only scope=per_viewer", player.getScoreboardName(), label);
    }

    /** High-level broadcast is intentionally server-global for comparison with directed system chat. */
    public void broadcastGlobalChat(MinecraftServer server, ServerPlayer actor) {
        String label = labelFor(actor);
        server.getPlayerList().broadcastSystemMessage(Component.literal("RIMS-CHAT " + label + " | global"), false);
        LOGGER.info("RIMS_UI chat_global owner={} label={} recipients={} scope=server_global", actor.getScoreboardName(), label, server.getPlayerList().getPlayers().stream().map(ServerPlayer::getScoreboardName).toList());
    }

    /** High-level vanilla display slot is server/world global, not per-player. */
    public void applyGlobalSidebar(ServerPlayer player) {
        ServerScoreboard sb = player.level().getServer().getScoreboard();
        String label = labelFor(player);
        Objective old = sb.getObjective(GLOBAL_OBJECTIVE);
        if (old != null) sb.removeObjective(old);
        Objective objective = sb.addObjective(GLOBAL_OBJECTIVE, ObjectiveCriteria.DUMMY, Component.literal("RIMS-UI GLOBAL " + label), ObjectiveCriteria.RenderType.INTEGER, false, null);
        sidebarLine(sb, objective, "rimsui_owner", 2, "owner " + player.getScoreboardName());
        sidebarLine(sb, objective, "rimsui_shared", 1, "global slot");
        sb.setDisplayObjective(DisplaySlot.SIDEBAR, objective);
        LOGGER.info("RIMS_UI global_sidebar_set owner={} label={} objective={} scope=server_global", player.getScoreboardName(), label, GLOBAL_OBJECTIVE);
    }

    public void clearGlobalSidebar(ServerPlayer player) {
        ServerScoreboard sb = player.level().getServer().getScoreboard();
        Objective objective = sb.getObjective(GLOBAL_OBJECTIVE);
        sb.setDisplayObjective(DisplaySlot.SIDEBAR, null);
        if (objective != null) sb.removeObjective(objective);
        LOGGER.info("RIMS_UI global_sidebar_clear owner={} existed={} scope=server_global", player.getScoreboardName(), objective != null);
    }

    /** Vanilla team is global and the fixed diagnostic team name intentionally exposes collisions. */
    public void applyGlobalTeam(ServerPlayer player) {
        ServerScoreboard sb = player.level().getServer().getScoreboard();
        String label = labelFor(player);
        PlayerTeam old = sb.getPlayerTeam(SHARED_TEAM);
        if (old != null) sb.removePlayerTeam(old);
        PlayerTeam team = sb.addPlayerTeam(SHARED_TEAM);
        team.setPlayerPrefix(Component.literal("[RIMS-UI " + label + "] "));
        sb.onTeamChanged(team);
        sb.addPlayerToTeam(player.getScoreboardName(), team);
        LOGGER.info("RIMS_UI global_team_set owner={} label={} team={} prefix=[RIMS-UI {}] scope=server_global", player.getScoreboardName(), label, SHARED_TEAM, label);
    }

    public void clearGlobalTeam(ServerPlayer player) {
        ServerScoreboard sb = player.level().getServer().getScoreboard();
        PlayerTeam team = sb.getPlayerTeam(SHARED_TEAM);
        if (team != null) sb.removePlayerTeam(team);
        LOGGER.info("RIMS_UI global_team_clear owner={} existed={} scope=server_global", player.getScoreboardName(), team != null);
    }

    public void resetAll(MinecraftServer server) {
        for (ServerPlayer online : server.getPlayerList().getPlayers()) clearFor(online);
        leases.clear();
        ServerScoreboard sb = server.getScoreboard();
        Objective global = sb.getObjective(GLOBAL_OBJECTIVE);
        if (global != null) { sb.setDisplayObjective(DisplaySlot.SIDEBAR, null); sb.removeObjective(global); }
        PlayerTeam team = sb.getPlayerTeam(SHARED_TEAM);
        if (team != null) sb.removePlayerTeam(team);
        // Remove only our own diagnostic objectives; never touch unrelated scoreboard state.
        for (Objective objective : new java.util.ArrayList<>(sb.getObjectives())) {
            if (objective.getName().startsWith("rimsui_")) sb.removeObjective(objective);
        }
        LOGGER.info("RIMS_UI reset_all server={} remainingLeases={}", server.getPlayerNames(), leases.size());
    }

    public void onDisconnect(ServerPlayer player) {
        Lease lease = leases.remove(player.getUUID());
        if (lease == null) return;
        lease.bossBar.removeAllPlayers();
        Objective objective = player.level().getServer().getScoreboard().getObjective(lease.objectiveName);
        if (objective != null) player.level().getServer().getScoreboard().removeObjective(objective);
        LOGGER.info("RIMS_UI disconnect_cleanup player={} label={} bossbarCleared=true directedSidebarRemoved={}", player.getScoreboardName(), lease.label, objective != null);
    }

    public String status(ServerPlayer player) {
        Lease lease = leases.get(player.getUUID());
        ServerScoreboard sb = player.level().getServer().getScoreboard();
        Objective global = sb.getObjective(GLOBAL_OBJECTIVE);
        PlayerTeam team = sb.getPlayerTeam(SHARED_TEAM);
        return "player=" + player.getScoreboardName() + " directedLease=" + (lease == null ? "none" : lease.label + "/bossbarPlayers=" + lease.bossBar.getPlayers().size() + "/objective=" + lease.objectiveName)
                + " globalSidebar=" + (global == null ? "absent" : global.getDisplayName().getString()) + " globalTeam=" + (team == null ? "absent" : team.getPlayerPrefix().getString() + " members=" + team.getPlayers());
    }
}
