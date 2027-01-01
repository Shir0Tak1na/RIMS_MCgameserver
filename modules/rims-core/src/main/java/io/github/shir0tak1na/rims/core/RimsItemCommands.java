package io.github.shir0tak1na.rims.core;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import io.github.shir0tak1na.rims.api.item.RimsItemDefinition;
import io.github.shir0tak1na.rims.api.item.RimsItemId;
import io.github.shir0tak1na.rims.api.item.RimsItemIdentification;
import io.github.shir0tak1na.rims.services.item.RimsItemService;
import java.util.stream.Collectors;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.item.ItemStack;

/** Operator and player diagnostics for the authored item catalogue; no gameplay effects yet. */
final class RimsItemCommands {
    private RimsItemCommands() {}

    static void register(RimsItemHost host) {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, selection) ->
                dispatcher.register(literal("rimsitem")
                        .executes(context -> help(context.getSource()))
                        .then(literal("inspect").executes(context -> inspect(host, context.getSource().getPlayerOrException())))
                        .then(literal("list").executes(context -> list(host, context.getSource())))
                        .then(literal("give")
                                .then(argument("id", IdentifierArgument.id())
                                        .executes(context -> give(host, context.getSource().getPlayerOrException(),
                                                IdentifierArgument.getId(context, "id").toString(), 1))
                                        .then(argument("count", IntegerArgument.integer(1, 99))
                                                .executes(context -> give(host, context.getSource().getPlayerOrException(),
                                                        IdentifierArgument.getId(context, "id").toString(),
                                                        IntegerArgument.getInteger(context, "count"))))))
                        .then(literal("reload")
                                .executes(context -> reload(host, context.getSource())))));
    }

    private static int help(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("[RIMS] /rimsitem inspect | list | give <id> [count] | reload (op level 2)"), false);
        return 1;
    }

    private static int inspect(RimsItemHost host, ServerPlayer player) {
        RimsItemService service = host.current().orElse(null);
        if (service == null) {
            player.sendSystemMessage(Component.literal("[RIMS] No item catalogue is active. Check the server log or ask an operator to run /rimsitem reload."));
            return 0;
        }
        ItemStack stack = player.getMainHandItem();
        RimsItemIdentification result = service.identify(stack);
        String message;
        if (result instanceof RimsItemIdentification.Valid valid) {
            RimsItemDefinition definition = valid.item().definition();
            StringBuilder authored = new StringBuilder();
            if (!definition.enchantments().isEmpty()) authored.append(", enchantments=").append(definition.enchantments());
            if (definition.unbreakable()) authored.append(", unbreakable=true");
            if (definition.maxDamage() != null) authored.append(", maxDamage=").append(definition.maxDamage());
            message = "[RIMS] Item VALID: id=" + valid.item().id() + ", name=" + definition.displayName()
                    + ", schema=" + valid.item().data().schemaVersion() + ", attributes=" + valid.item().data().attributes()
                    + ", carrier=" + definition.carrier() + ", count=" + stack.getCount()
                    + ", maxStack=" + stack.getMaxStackSize() + authored;
        } else if (result instanceof RimsItemIdentification.Invalid invalid) {
            message = "[RIMS] Item INVALID: claimed=" + invalid.claimedId().map(RimsItemId::asString).orElse("unknown")
                    + ", reason=" + invalid.reason() + ", count=" + stack.getCount();
        } else {
            message = "[RIMS] NOT A RIMS ITEM: ordinary vanilla or empty hand (" + stack.getItem() + ")";
        }
        player.sendSystemMessage(Component.literal(message));
        return 1;
    }

    private static int list(RimsItemHost host, CommandSourceStack source) {
        RimsItemService service = host.current().orElse(null);
        if (service == null) {
            source.sendFailure(Component.literal("[RIMS] No item catalogue is active."));
            return 0;
        }
        String ids = service.registry().definitions().stream().map(definition -> definition.id().asString())
                .collect(Collectors.joining(", "));
        source.sendSuccess(() -> Component.literal("[RIMS] Authored items (" + service.registry().size() + ", generation "
                + host.generation() + "): " + ids), false);
        return 1;
    }

    private static int give(RimsItemHost host, ServerPlayer player, String rawId, int count) {
        RimsItemService service = host.current().orElse(null);
        if (service == null) {
            player.sendSystemMessage(Component.literal("[RIMS] No item catalogue is active."));
            return 0;
        }
        RimsItemId id = RimsItemId.parse(rawId).orElse(null);
        if (id == null || service.registry().find(id).isEmpty()) {
            player.sendSystemMessage(Component.literal("[RIMS] Unknown authored item: " + rawId));
            return 0;
        }
        ItemStack stack;
        try {
            stack = service.create(id, count);
        } catch (IllegalArgumentException rejected) {
            player.sendSystemMessage(Component.literal("[RIMS] Cannot give " + id + ": " + rejected.getMessage()));
            return 0;
        }
        if (!player.getInventory().add(stack)) {
            player.sendSystemMessage(Component.literal("[RIMS] Inventory full; nothing was given."));
            return 0;
        }
        player.sendSystemMessage(Component.literal("[RIMS] Gave " + count + " x " + service.registry().find(id).orElseThrow().displayName()
                + " (" + id + "). Hold it and run /rimsitem inspect."));
        return 1;
    }

    private static int reload(RimsItemHost host, CommandSourceStack source) {
        // Check in the handler: MC 26.4/Fabric command metadata accepts only vanilla permission checks here.
        if (!source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
            source.sendFailure(Component.literal("[RIMS] Reload requires gamemaster command permission (op level 2)."));
            return 0;
        }
        RimsItemReloadResult result = host.reload();
        if (result.accepted()) {
            source.sendSuccess(() -> Component.literal("[RIMS] Reloaded " + result.activeDefinitions() + " item(s) from "
                    + result.filesRead() + " file(s); generation " + result.activeGeneration() + "."), true);
            return 1;
        }
        source.sendFailure(Component.literal("[RIMS] Reload rejected; generation " + result.activeGeneration() + " with "
                + result.activeDefinitions() + " item(s) remains active. Issues: " + result.diagnostics().size()
                + " (full details in server log)."));
        for (String diagnostic : result.diagnostics()) {
            source.sendFailure(Component.literal("[RIMS]   " + diagnostic));
        }
        return 0;
    }
}
