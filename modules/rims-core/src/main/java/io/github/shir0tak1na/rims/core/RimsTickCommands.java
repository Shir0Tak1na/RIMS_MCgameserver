package io.github.shir0tak1na.rims.core;

import static net.minecraft.commands.Commands.literal;

import io.github.shir0tak1na.rims.api.schedule.TickTaskStatus;
import java.util.List;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;

/**
 * Operator diagnostics for the mod-side tick scheduler: {@code /rimsticks list} prints every mounted
 * chain with its interval, phase, run count and failure count, in registration order.
 *
 * <p>The command deliberately declares no argument type at all: the vanilla-registered literal is
 * the only node, which keeps the dispatcher free of the identifier argument that crashes this
 * Minecraft version, and lets any command source inspect the chain.</p>
 */
final class RimsTickCommands {
    private RimsTickCommands() {
    }

    static void register(RimsTickHost host) {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, selection) ->
                dispatcher.register(literal("rimsticks")
                        .executes(context -> help(context.getSource()))
                        .then(literal("list").executes(context -> list(host, context.getSource())))));
    }

    private static int help(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal(RimsTickFormat.helpLine()), false);
        return 1;
    }

    private static int list(RimsTickHost host, CommandSourceStack source) {
        List<TickTaskStatus> statuses = host.statuses();
        source.sendSuccess(() -> Component.literal(RimsTickFormat.listHeader(host.tick(),
                statuses.size(), host.pendingOnceTasks())), false);
        for (String line : RimsTickFormat.listTasks(statuses)) {
            source.sendSuccess(() -> Component.literal(line), false);
        }
        return 1;
    }
}
