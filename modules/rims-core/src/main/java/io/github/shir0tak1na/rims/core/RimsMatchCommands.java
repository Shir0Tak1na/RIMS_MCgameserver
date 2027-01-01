package io.github.shir0tak1na.rims.core;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import io.github.shir0tak1na.rims.api.match.MatchRosterView;
import io.github.shir0tak1na.rims.api.match.MatchState;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * {@code /pubbgame}: the command surface of the minimal PUBB round orchestration.
 *
 * <p>The legacy datapack opened a round from scoreboards written by the lobby and by signs, and the
 * migrated slices still own none of the map generation and airdrop; the only world this command owns
 * is the single pre-created arena dimension behind {@link RimsArenaService}. This command therefore
 * drives the whole round by hand: participants register themselves, an operator starts the round,
 * enters it, eliminates players and stops it. Every transition goes through {@link RimsMatchOffice},
 * so the state machine and the roster stay in step.</p>
 *
 * <p>Three subcommands also move players: {@code join} drops the registering player into the arena,
 * {@code go} drops every still-alive participant there, and {@code status} reports whether the arena
 * dimension is loaded, how many participants are currently inside it and the most recent arena
 * clean-up. {@code stop} also runs the clean-up, so a round ends on the same world state it started
 * from.</p>
 *
 * <p>{@code build} is the mapgen v0 entry point: it drops whatever the four legacy colour templates
 * still need into the arena through {@link RimsMapgenService} and echoes
 * {@code state= placed= skipped= failed= blocks=}; after a degraded pass it retries only the failed
 * slots. {@code rebuild} places all four again and overwrites what is already there. {@code status}
 * also reports {@code mapgen=<idle|built|degraded> (<placed>/4)} on its own line.</p>
 *
 * <p>Subcommands that change the round or the world - {@code start}, {@code go}, {@code stop},
 * {@code eliminate}, {@code build}, {@code rebuild} -
 * check {@link Permissions#COMMANDS_GAMEMASTER} inside the handler, exactly like
 * {@link RimsItemCommands#reload}: the dispatcher metadata of this Minecraft version accepts only
 * vanilla permission checks, so no Brigadier requirement is declared. {@code join}, {@code leave},
 * {@code status} and the bare command stay open to every source. {@code eliminate} takes the vanilla
 * {@link EntityArgument#player()} selector, so the dispatcher resolves and validates the target and
 * this class never parses a player name itself; no string argument type is used.</p>
 *
 * <p>Elimination is no longer command-only: a real death and {@code /pubbgame eliminate} both run
 * {@link RimsEliminationChain} through {@link RimsEliminationService}, so the roster change, the
 * spectator switch, the arena spectator spawn, the broadcast and the remembered last elimination
 * happen exactly once per participant on either path, and {@code /pubbgame status} cannot tell the
 * two apart. {@code /pubbgame leave} reaches the same chain through
 * {@link RimsMatchOffice#leave(String, RimsEliminationEffects)} once the round is running, because
 * walking out of a live round is an elimination; before the round it keeps the plain sign-up
 * semantics. The subcommand handlers only forward: every phase decision is made in the office.</p>
 */
final class RimsMatchCommands {
    private static final Logger LOGGER = LoggerFactory.getLogger(RimsCore.MOD_ID);

    private RimsMatchCommands() {
    }

    static void register(RimsTickHost host) {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, selection) ->
                dispatcher.register(literal("pubbgame")
                        .executes(context -> status(host, context.getSource()))
                        .then(literal("join")
                                .executes(context -> join(host, context.getSource())))
                        .then(literal("leave")
                                .executes(context -> leave(host, context.getSource())))
                        .then(literal("start")
                                .executes(context -> start(host, context.getSource())))
                        .then(literal("go")
                                .executes(context -> go(host, context.getSource())))
                        .then(literal("build")
                                .executes(context -> build(context.getSource())))
                        .then(literal("rebuild")
                                .executes(context -> rebuild(context.getSource())))
                        .then(literal("stop")
                                .executes(context -> stop(host, context.getSource())))
                        .then(literal("status")
                                .executes(context -> status(host, context.getSource())))
                        .then(literal("eliminate")
                                .then(argument("player", EntityArgument.player())
                                        .executes(context -> eliminate(host, context.getSource(),
                                                EntityArgument.getPlayer(context, "player")))))));
    }

    private static int join(RimsTickHost host, CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(RimsFeedback.failure(RimsMatchFormat.notPlayer()));
            return 0;
        }
        RimsMatchOffice office = host.matchOffice();
        String id = RimsParticipantIds.of(player);
        MatchState state = office.flow().state();
        // An eliminated participant never regains a place in the round: the roster keeps them in the
        // match as a spectator, and a join must not turn that spectator back into a survivor.
        if (office.isEliminated(id)) {
            source.sendFailure(RimsFeedback.failure(
                    RimsMatchFormat.joinEliminated(id, office.roster().aliveCount())));
            return 0;
        }
        // Sign-up is only open before the fight: a mid-round join would add a survivor the round never
        // counted, which no HUD, broadcast or win rule ever saw.
        if (!office.isParticipant(id) && !joinOpen(state)) {
            source.sendFailure(RimsFeedback.failure(RimsMatchFormat.joinClosed(state)));
            return 0;
        }
        // A record an interrupted restore still owns must be finished first: it no longer covers the
        // whole backpack, so isolating the player again would hand the saved stacks out twice later.
        if (RimsArenaService.restorePending(id)) {
            RimsArenaRestore.Outcome retried =
                    RimsArenaService.restoreParticipant(source.getServer(), player);
            if (!retried.restored()) {
                source.sendFailure(RimsFeedback.failure(RimsMatchFormat.joinRestorePending(id, retried)));
                return 0;
            }
        }
        office.join(id);
        source.sendSuccess(() -> RimsFeedback.success(
                RimsMatchFormat.joined(id, office.roster().matchPlayers())), false);
        // A registered participant is dropped into the arena right away; a missing arena only warns.
        RimsArenaService.sendToArena(player);
        return 1;
    }

    /**
     * Whether a new participant may register in this phase, the legacy sign-up window.
     *
     * @param state the state the flow is in
     * @return {@code true} for {@link MatchState#IDLE} and {@link MatchState#AIRDROP}
     */
    private static boolean joinOpen(MatchState state) {
        return state == MatchState.IDLE || state == MatchState.AIRDROP;
    }

    private static int leave(RimsTickHost host, CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(RimsFeedback.failure(RimsMatchFormat.notPlayer()));
            return 0;
        }
        // The office decides whether this is a pre-round leave or an in-round elimination, so the
        // rule has one home and the handler only renders the answer it gets back.
        String id = RimsParticipantIds.of(player);
        RimsMatchOffice.LeaveResult result = host.matchOffice().leave(id,
                RimsEliminationService.effects(source.getServer()));
        if (result.kind() == RimsMatchOffice.LeaveKind.NOT_IN_ROSTER) {
            source.sendFailure(RimsFeedback.failure(RimsMatchFormat.notInRoster(id, result.players())));
            return 0;
        }
        if (result.kind() == RimsMatchOffice.LeaveKind.ALREADY_ELIMINATED) {
            source.sendFailure(RimsFeedback.failure(RimsMatchFormat.alreadyEliminated(id, result.alive())));
            return 0;
        }
        if (result.eliminated()) {
            source.sendSuccess(() -> RimsFeedback.warning(
                    RimsMatchFormat.leftAsEliminated(id, result.alive())), false);
            return 1;
        }
        // The participant is back in the lobby: hand them the state the arena took away.
        RimsArenaRestore.Outcome restore = RimsArenaService.restoreParticipant(source.getServer(), player);
        if (restore.snapshotMissing()) {
            LOGGER.debug("[RIMS] /pubbgame leave: {} had no pre-arena snapshot; nothing to restore", id);
        } else if (!restore.restored()) {
            LOGGER.warn("[RIMS] /pubbgame leave: pre-arena state of {} was not fully restored ({})",
                    id, restore);
        }
        LOGGER.info("[RIMS] /pubbgame leave: restored={}/1 participant={} outcome={}",
                restore.restored() ? 1 : 0, id, restore);
        source.sendSuccess(() -> RimsFeedback.success(RimsMatchFormat.left(id, result.players())), false);
        return 1;
    }

    private static int start(RimsTickHost host, CommandSourceStack source) {
        if (!requireGamemaster(source, "start")) {
            return 0;
        }
        RimsMatchOffice office = host.matchOffice();
        MatchState before = office.flow().state();
        Optional<String> rejected = office.start();
        if (rejected.isPresent()) {
            source.sendFailure(RimsFeedback.failure(RimsMatchFormat.startRejected(rejected.get())));
            return 0;
        }
        MatchState after = office.flow().state();
        source.sendSuccess(() -> RimsFeedback.success(
                RimsMatchFormat.transitioned("对局开始", before, after)), true);
        return 1;
    }

    private static int go(RimsTickHost host, CommandSourceStack source) {
        if (!requireGamemaster(source, "go")) {
            return 0;
        }
        RimsMatchOffice office = host.matchOffice();
        MatchState before = office.flow().state();
        Optional<String> rejected = office.beginRunning();
        if (rejected.isPresent()) {
            source.sendFailure(RimsFeedback.failure(RimsMatchFormat.runningRejected(rejected.get())));
            return 0;
        }
        MatchState after = office.flow().state();
        source.sendSuccess(() -> RimsFeedback.success(
                RimsMatchFormat.transitioned("进入对局", before, after)), true);
        // The round now runs in the arena: every still-alive participant is moved there.
        sendAliveToArena(office, source.getServer());
        return 1;
    }

    /**
     * Moves every still-alive participant into the arena, resolving each roster id to its online player.
     *
     * <p>The roster stores participant ids, not player objects, so the online player is looked up by
     * name. A participant that is offline is skipped with a warning: a round is never cancelled by a
     * player who disconnected while the operator entered it.</p>
     *
     * @param office the round whose roster names the participants
     * @param server the running server, {@code null} only while the server is shutting down
     */
    private static void sendAliveToArena(RimsMatchOffice office, MinecraftServer server) {
        if (server == null) {
            LOGGER.warn("[RIMS] /pubbgame go: no server attached; skipping the arena teleports");
            return;
        }
        for (String id : office.roster().aliveIds()) {
            ServerPlayer player = server.getPlayerList().getPlayerByName(id);
            if (player == null) {
                LOGGER.warn("[RIMS] /pubbgame go: alive participant {} is not online; not sent to the arena", id);
                continue;
            }
            RimsArenaService.sendToArena(player);
        }
    }

    private static int stop(RimsTickHost host, CommandSourceStack source) {
        if (!requireGamemaster(source, "stop")) {
            return 0;
        }
        RimsMatchOffice office = host.matchOffice();
        // Read the participants before the roster is cleared: every one of them - survivors and the
        // spectators parked by an elimination alike - goes back to their pre-arena state.
        List<String> participants = office.roster().ids();
        int cleared = participants.size();
        RimsArenaRestore.Summary summary =
                RimsArenaService.restoreParticipants(source.getServer(), participants);
        office.stop();
        source.sendSuccess(() -> RimsFeedback.success(RimsMatchFormat.stopped(cleared)), true);
        LOGGER.info("[RIMS] /pubbgame stop: {} of {} participant(s) restored to their pre-arena state"
                + " ({})", summary.restored(), cleared, summary.describe());
        // "skipped" is every participant this call did not fully restore, and that includes the ones a
        // respawn or reconnect retry already handed back - the record is gone by then. Only the ids the
        // store still holds are actually outstanding, and naming the others as "still in the store" was
        // the misleading half of a live run: a participant restored on respawn was reported as stuck.
        List<String> stillHeld = summary.skipped().stream()
                .filter(RimsArenaService::hasSnapshot)
                .toList();
        if (!stillHeld.isEmpty()) {
            LOGGER.warn("[RIMS] /pubbgame stop: the pre-arena state of {} participant(s) is still held:"
                    + " {} (a retry runs on respawn and on reconnect, or the next /pubbgame stop)",
                    stillHeld.size(), String.join(",", stillHeld));
        } else if (!summary.complete()) {
            LOGGER.info("[RIMS] /pubbgame stop: every participant the store still knew about is back;"
                    + " the skipped ones had already been restored by an earlier retry ({})",
                    summary.skipList());
        }
        // The office stays pure Java: the world-side clean-up runs here, outside it.
        ResetReport reset = RimsArenaService.resetArena(source.getServer());
        source.sendSuccess(() -> RimsFeedback.detail(RimsMatchFormat.arenaResetLine(reset)), false);
        return 1;
    }

    /**
     * {@code /pubbgame build}: places whatever mapgen v0 still has to place.
     *
     * <p>Resolves {@code rims:arena} first and refuses with a chat line when the dimension is not
     * loaded, because the service needs a level. The service never throws: a missing template or a
     * refused placement becomes one failed slot, the remaining slots are still attempted, and this
     * handler prints the {@code state=} counters plus one line per failed slot. After a
     * {@link MapgenState#DEGRADED} pass a plain build retries only the failed slots, so restoring a
     * template and building again picks it up without re-placing the slots that already landed.</p>
     *
     * @param source the command source that asked for the build
     * @return {@code 1} when the map is complete afterwards, {@code 0} otherwise
     */
    private static int build(CommandSourceStack source) {
        return build(source, false);
    }

    /**
     * {@code /pubbgame rebuild}: places all four colour templates again.
     *
     * <p>The forced counterpart of {@code build}: it skips no slot, so it <strong>overwrites the
     * structures that are already in the arena</strong>. Same permission, same feedback shape.</p>
     *
     * @param source the command source that asked for the rebuild
     * @return {@code 1} when the map is complete afterwards, {@code 0} otherwise
     */
    private static int rebuild(CommandSourceStack source) {
        return build(source, true);
    }

    private static int build(CommandSourceStack source, boolean rebuild) {
        if (!requireGamemaster(source, rebuild ? "rebuild" : "build")) {
            return 0;
        }
        Optional<ServerLevel> arena = RimsArenaService.arena(source.getServer());
        if (arena.isEmpty()) {
            source.sendFailure(RimsFeedback.failure(RimsMapgenFormat.arenaMissing()));
            return 0;
        }
        BuildReport report = rebuild
                ? RimsMapgenService.rebuild(arena.get())
                : RimsMapgenService.build(arena.get());
        source.sendSuccess(() -> report.built()
                ? RimsFeedback.success(RimsMapgenFormat.builtLine(report))
                : RimsFeedback.warning(RimsMapgenFormat.builtLine(report)), true);
        for (String line : RimsMapgenFormat.failureLines(report)) {
            source.sendFailure(RimsFeedback.failure(line));
        }
        return report.built() ? 1 : 0;
    }

    private static int eliminate(RimsTickHost host, CommandSourceStack source, ServerPlayer target) {
        if (!requireGamemaster(source, "eliminate")) {
            return 0;
        }
        // The same entry as a death: roster, spectator switch, spectator spawn, broadcast, lastEliminated.
        String id = RimsParticipantIds.of(target);
        EliminationOutcome outcome = RimsEliminationService.eliminate(host.matchOffice(), id,
                source.getServer());
        if (!outcome.eliminated()) {
            source.sendFailure(RimsFeedback.failure(RimsMatchFormat.eliminateRejected(id)));
            return 0;
        }
        if (outcome.kind() == EliminationOutcome.Kind.ELIMINATED_OFFLINE) {
            // The selector only names online players, so this is a guard, not a reachable path today.
            source.sendSuccess(() -> RimsFeedback.warning(
                    RimsMatchFormat.eliminatedOffline(id, outcome.alive())), true);
            return 1;
        }
        source.sendSuccess(() -> RimsFeedback.success(
                RimsMatchFormat.eliminated(id, outcome.alive())), true);
        return 1;
    }

    private static int status(RimsTickHost host, CommandSourceStack source) {
        RimsMatchOffice office = host.matchOffice();
        MatchRosterView roster = office.roster();
        source.sendSuccess(() -> RimsFeedback.success(RimsMatchFormat.statusLine(office.flow().state(),
                office.flow().timer(), roster.matchPlayers(), roster.aliveCount(),
                office.eliminatedCount(), office.lastEliminated(), office.lastOutcome())), false);
        MinecraftServer server = source.getServer();
        source.sendSuccess(() -> RimsFeedback.detail(RimsMatchFormat.arenaStatusLine(
                RimsArenaService.loaded(server), RimsArenaService.arenaPlayers(server, roster))), false);
        source.sendSuccess(() -> RimsFeedback.detail(RimsMatchFormat.arenaResetLine(
                RimsArenaService.lastReset().orElse(null))), false);
        source.sendSuccess(() -> RimsFeedback.detail(RimsMapgenFormat.statusLine(
                RimsMapgenService.lastBuild().orElse(null))), false);
        return 1;
    }

    private static boolean requireGamemaster(CommandSourceStack source, String action) {
        // Check in the handler: MC 26.4/Fabric command metadata accepts only vanilla permission checks here.
        if (source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
            return true;
        }
        source.sendFailure(RimsFeedback.failure(RimsMatchFormat.permissionDenied(action)));
        return false;
    }
}
