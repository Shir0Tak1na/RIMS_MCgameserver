package io.github.shir0tak1na.rims.core;

import static net.minecraft.commands.Commands.literal;

import io.github.shir0tak1na.rims.api.runtime.LootCatalog;
import io.github.shir0tak1na.rims.api.runtime.LootPool;
import io.github.shir0tak1na.rims.services.loot.LootCatalogHost;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;

/** Operator diagnostics for the authored loot catalogue; no draws or gameplay effects yet. */
final class RimsLootCommands {
    private RimsLootCommands() {}

    static void register(LootCatalogHost host) {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, selection) ->
                dispatcher.register(literal("rimsloot")
                        .executes(context -> help(context.getSource()))
                        .then(literal("list").executes(context -> list(host, context.getSource())))
                        .then(literal("reload").executes(context -> reload(host, context.getSource())))));
    }

    private static int help(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("[RIMS] /rimsloot list | reload (op level 2)"), false);
        return 1;
    }

    private static int list(LootCatalogHost host, CommandSourceStack source) {
        LootCatalog catalogue = host.current().orElse(null);
        if (catalogue == null) {
            source.sendFailure(Component.literal(
                    "[RIMS] No loot catalogue is active. Check the server log or ask an operator to run /rimsloot reload."));
            return 0;
        }
        source.sendSuccess(() -> Component.literal("[RIMS] Loot catalogue: generation " + host.generation()
                + ", pools " + catalogue.poolCount() + ", hash " + catalogue.contentHash()), false);
        for (LootPool pool : catalogue.pools().values()) {
            source.sendSuccess(() -> Component.literal("[RIMS]   " + pool.id() + " (" + pool.entries().size()
                    + " entries)"), false);
        }
        return 1;
    }

    private static int reload(LootCatalogHost host, CommandSourceStack source) {
        // Check in the handler: MC 26.4/Fabric command metadata accepts only vanilla permission checks here.
        if (!source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
            source.sendFailure(Component.literal("[RIMS] Reload requires gamemaster command permission (op level 2)."));
            return 0;
        }
        LootCatalogHost.ReloadResult result = host.reload();
        if (result.accepted()) {
            source.sendSuccess(() -> Component.literal("[RIMS] Loaded " + result.activePools() + " loot pool(s) from "
                    + result.filesRead() + " file(s); generation " + result.activeGeneration() + ", hash "
                    + result.contentHash() + "."), true);
            return 1;
        }
        source.sendFailure(Component.literal("[RIMS] Reload rejected; generation " + result.activeGeneration()
                + " with " + result.activePools() + " pool(s) remains active. Issues: " + result.diagnostics().size()
                + " (full details in server log)."));
        for (String diagnostic : result.diagnostics()) {
            source.sendFailure(Component.literal("[RIMS]   " + diagnostic));
        }
        return 0;
    }
}
