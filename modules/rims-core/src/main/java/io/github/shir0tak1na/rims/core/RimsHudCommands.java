package io.github.shir0tak1na.rims.core;

import static net.minecraft.commands.Commands.literal;

import java.util.Optional;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;

/**
 * Operator diagnostics for the PUBB HUD: {@code /pubbhud} prints the live title, colour, visibility,
 * member count and the tick of the most recent refresh.
 *
 * <p>The command deliberately declares no argument node at all - the vanilla-registered literal is
 * the only node - which keeps the dispatcher free of the argument types that crash this Minecraft
 * version and lets any command source inspect the bar.</p>
 */
final class RimsHudCommands {
    private RimsHudCommands() {
    }

    static void register(RimsTickHost host) {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, selection) ->
                dispatcher.register(literal("pubbhud")
                        .executes(context -> show(host, context.getSource()))));
    }

    private static int show(RimsTickHost host, CommandSourceStack source) {
        Optional<RimsHudHost> hud = host.hud();
        if (hud.isEmpty()) {
            source.sendFailure(Component.literal(RimsHudFormat.notMountedLine()));
            return 0;
        }
        RimsHudHost bar = hud.get();
        source.sendSuccess(() -> Component.literal(RimsHudFormat.statusLine(bar.title(), bar.color(),
                bar.visible(), bar.memberCount(), bar.lastRefreshTick())), false);
        return 1;
    }
}
