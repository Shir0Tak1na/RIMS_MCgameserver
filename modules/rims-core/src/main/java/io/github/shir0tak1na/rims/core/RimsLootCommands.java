package io.github.shir0tak1na.rims.core;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import io.github.shir0tak1na.rims.api.loot.LootTable;
import io.github.shir0tak1na.rims.api.runtime.LootPool;
import io.github.shir0tak1na.rims.services.loot.LootCatalogHost;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.permissions.Permissions;

/** Operator diagnostics for the authored loot table; no draws or gameplay effects yet. */
final class RimsLootCommands {
    private RimsLootCommands() {}

    static void register(LootCatalogHost host) {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, selection) ->
                dispatcher.register(literal("rimsloot")
                        .executes(context -> help(context.getSource()))
                        .then(literal("list").executes(context -> list(host, context.getSource())))
                        .then(literal("show")
                                .then(argument("pool", IdentifierArgument.id())
                                        .executes(context -> show(host, context.getSource(),
                                                IdentifierArgument.getId(context, "pool").toString()))))
                        .then(literal("reload").executes(context -> reload(host, context.getSource())))));
    }

    private static int help(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("[RIMS] /rimsloot list | show <pool> | reload (op level 2)"),
                false);
        return 1;
    }

    private static int list(LootCatalogHost host, CommandSourceStack source) {
        LootTable table = host.current().orElse(null);
        if (table == null) {
            source.sendFailure(Component.literal(RimsLootFormat.noActiveTable()));
            return 0;
        }
        source.sendSuccess(() -> Component.literal(RimsLootFormat.listHeader(host.generation(),
                table.poolCount(), table.contentHash())), false);
        for (LootPool pool : table.catalog().pools().values()) {
            source.sendSuccess(() -> Component.literal(RimsLootFormat.listPool(pool, table.counts(pool.id()))),
                    false);
        }
        return 1;
    }

    private static int show(LootCatalogHost host, CommandSourceStack source, String poolId) {
        LootTable table = host.current().orElse(null);
        if (table == null) {
            source.sendFailure(Component.literal(RimsLootFormat.noActiveTable()));
            return 0;
        }
        LootPool pool = table.catalog().pool(poolId).orElse(null);
        if (pool == null) {
            source.sendFailure(Component.literal(RimsLootFormat.unknownPool(poolId)));
            return 0;
        }
        source.sendSuccess(() -> Component.literal(RimsLootFormat.showHeader(pool, table.counts(poolId))), false);
        for (String line : RimsLootFormat.showEntries(pool, table.counts(poolId))) {
            source.sendSuccess(() -> Component.literal(line), false);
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
