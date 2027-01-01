package io.github.shir0tak1na.rims.core;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import io.github.shir0tak1na.rims.api.match.MatchAlert;
import io.github.shir0tak1na.rims.api.match.MatchFlow;
import io.github.shir0tak1na.rims.api.match.MatchState;
import java.util.Optional;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;

/**
 * Operator diagnostics for the PUBB match flow: {@code /pubbflow} prints the state machine and the
 * last watchdog alert, {@code /pubbflow set <code>} drives it by hand instead of waiting for the
 * legacy {@code scoreboard players set #state rims_game} rule.
 *
 * <p>The argument is the vanilla {@link IntegerArgument} bounded to the eight legacy codes, not a
 * string, so an out-of-range value is rejected by the dispatcher before the handler runs. The
 * permission check sits inside the handler for {@code set} only, mirroring
 * {@link RimsItemCommands#reload} - reading the state is safe for any command source.</p>
 */
final class RimsFlowCommands {
    private RimsFlowCommands() {
    }

    static void register(RimsTickHost host) {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, selection) ->
                dispatcher.register(literal("pubbflow")
                        .executes(context -> show(host, context.getSource()))
                        .then(literal("set")
                                .then(argument("code", IntegerArgument.integer(0, 7))
                                        .executes(context -> set(host, context.getSource(),
                                                IntegerArgument.getInteger(context, "code")))))));
    }

    private static int show(RimsTickHost host, CommandSourceStack source) {
        MatchFlow flow = host.matchFlow();
        source.sendSuccess(() -> Component.literal(RimsFlowFormat.statusLine(flow.state(),
                flow.timer(), flow.lastState())), false);
        Optional<MatchAlert> lastAlert = host.lastMatchAlert();
        source.sendSuccess(() -> Component.literal(RimsFlowFormat.alertLine(lastAlert)), false);
        return 1;
    }

    private static int set(RimsTickHost host, CommandSourceStack source, int code) {
        // Check in the handler: MC 26.4/Fabric command metadata accepts only vanilla permission checks here.
        if (!source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
            source.sendFailure(Component.literal(
                    "[RIMS] /pubbflow set requires gamemaster command permission (op level 2)."));
            return 0;
        }
        Optional<MatchState> next = MatchState.fromCode(code);
        if (next.isEmpty()) {
            source.sendFailure(Component.literal("[RIMS] Unknown match state code: " + code
                    + " (expected 0..7)."));
            return 0;
        }
        MatchFlow flow = host.matchFlow();
        MatchState previous = flow.state();
        flow.setState(next.get());
        if (previous == next.get()) {
            source.sendSuccess(() -> Component.literal(
                    RimsFlowFormat.setStateUnchanged(previous, flow.timer())), true);
            return 1;
        }
        source.sendSuccess(() -> Component.literal(RimsFlowFormat.setStateChanged(previous, next.get())), true);
        return 1;
    }
}
