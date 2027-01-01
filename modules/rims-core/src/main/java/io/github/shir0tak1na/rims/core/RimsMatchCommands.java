package io.github.shir0tak1na.rims.core;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import io.github.shir0tak1na.rims.api.match.MatchRoster;
import io.github.shir0tak1na.rims.api.match.MatchState;
import java.util.Optional;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;

/**
 * {@code /pubbgame}: the command surface of the minimal PUBB round orchestration.
 *
 * <p>The legacy datapack opened a round from scoreboards written by the lobby and by signs, and the
 * migrated slices still own none of the map generation, airdrop and arena dimension. This command
 * therefore drives the whole round by hand: participants register themselves, an operator starts the
 * round, enters it, eliminates players and stops it. Every transition goes through
 * {@link RimsMatchOffice}, so the state machine and the roster stay in step.</p>
 *
 * <p>Subcommands that change the round - {@code start}, {@code go}, {@code stop}, {@code eliminate} -
 * check {@link Permissions#COMMANDS_GAMEMASTER} inside the handler, exactly like
 * {@link RimsItemCommands#reload}: the dispatcher metadata of this Minecraft version accepts only
 * vanilla permission checks, so no Brigadier requirement is declared. {@code join}, {@code leave},
 * {@code status} and the bare command stay open to every source. {@code eliminate} takes the vanilla
 * {@link EntityArgument#player()} selector, so the dispatcher resolves and validates the target and
 * this class never parses a player name itself; no string argument type is used.</p>
 *
 * <p>Elimination is no longer command-only: {@link RimsEliminationService} eliminates a participant
 * from a real death through the same {@link RimsMatchOffice#eliminate(String)} choke point, so
 * {@code /pubbgame status} reports the command and the death path identically and the manual
 * subcommand stays as the operator override.</p>
 */
final class RimsMatchCommands {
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
            source.sendFailure(Component.literal(RimsMatchFormat.notPlayer()));
            return 0;
        }
        MatchRoster roster = host.matchOffice().roster();
        String id = RimsParticipantIds.of(player);
        roster.join(id);
        source.sendSuccess(() -> Component.literal(RimsMatchFormat.joined(id, roster.matchPlayers())), false);
        return 1;
    }

    private static int leave(RimsTickHost host, CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(Component.literal(RimsMatchFormat.notPlayer()));
            return 0;
        }
        MatchRoster roster = host.matchOffice().roster();
        String id = RimsParticipantIds.of(player);
        if (!roster.leave(id)) {
            source.sendFailure(Component.literal(RimsMatchFormat.notInRoster(id, roster.matchPlayers())));
            return 0;
        }
        source.sendSuccess(() -> Component.literal(RimsMatchFormat.left(id, roster.matchPlayers())), false);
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
            source.sendFailure(Component.literal(RimsMatchFormat.startRejected(rejected.get())));
            return 0;
        }
        MatchState after = office.flow().state();
        source.sendSuccess(() -> Component.literal(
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
            source.sendFailure(Component.literal(RimsMatchFormat.runningRejected(rejected.get())));
            return 0;
        }
        MatchState after = office.flow().state();
        source.sendSuccess(() -> Component.literal(
                RimsMatchFormat.transitioned("进入对局", before, after)), true);
        return 1;
    }

    private static int stop(RimsTickHost host, CommandSourceStack source) {
        if (!requireGamemaster(source, "stop")) {
            return 0;
        }
        MatchRoster roster = host.matchOffice().roster();
        int cleared = roster.matchPlayers();
        host.matchOffice().stop();
        source.sendSuccess(() -> Component.literal(RimsMatchFormat.stopped(cleared)), true);
        return 1;
    }

    private static int eliminate(RimsTickHost host, CommandSourceStack source, ServerPlayer target) {
        if (!requireGamemaster(source, "eliminate")) {
            return 0;
        }
        RimsMatchOffice office = host.matchOffice();
        String id = RimsParticipantIds.of(target);
        if (!office.eliminate(id)) {
            source.sendFailure(Component.literal(RimsMatchFormat.eliminateRejected(id)));
            return 0;
        }
        int alive = office.roster().aliveCount();
        source.sendSuccess(() -> Component.literal(RimsMatchFormat.eliminated(id, alive)), true);
        return 1;
    }

    private static int status(RimsTickHost host, CommandSourceStack source) {
        RimsMatchOffice office = host.matchOffice();
        MatchRoster roster = office.roster();
        source.sendSuccess(() -> Component.literal(RimsMatchFormat.statusLine(office.flow().state(),
                office.flow().timer(), roster.matchPlayers(), roster.aliveCount(),
                office.eliminatedCount(), office.lastEliminated(), office.lastOutcome())), false);
        return 1;
    }

    private static boolean requireGamemaster(CommandSourceStack source, String action) {
        // Check in the handler: MC 26.4/Fabric command metadata accepts only vanilla permission checks here.
        if (source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
            return true;
        }
        source.sendFailure(Component.literal(RimsMatchFormat.permissionDenied(action)));
        return false;
    }
}
