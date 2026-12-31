package io.github.shir0tak1na.rims.spike.ui;

import static net.minecraft.commands.Commands.literal;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Diagnostic entrypoint for the isolated RFM-008 experiment. Never bundled into production. */
public final class RimsUiSpikeMod implements ModInitializer {
    public static final String MOD_ID = "rims-rfm008-spike";
    private static final Logger LOGGER = LoggerFactory.getLogger("rims-rfm008");
    private final UiIsolationService ui = new UiIsolationService();

    @Override public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> dispatcher.register(literal("rimsui")
                .executes(context -> help(context.getSource()))
                .then(literal("apply").executes(context -> apply(context.getSource())))
                .then(literal("clear").executes(context -> clear(context.getSource())))
                .then(literal("chat").executes(context -> chat(context.getSource())))
                .then(literal("global-chat").executes(context -> globalChat(context.getSource())))
                .then(literal("global-sidebar").executes(context -> globalSidebar(context.getSource())))
                .then(literal("global-team").executes(context -> globalTeam(context.getSource())))
                .then(literal("clear-global").executes(context -> clearGlobal(context.getSource())))
                .then(literal("reset").executes(context -> reset(context.getSource())))
                .then(literal("status").executes(context -> status(context.getSource())))));
        ServerPlayConnectionEvents.DISCONNECT.register((listener, server) -> ui.onDisconnect(listener.player));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> { ui.resetAll(server); LOGGER.info("RIMS_UI stopping"); });
        LOGGER.info("RIMS_UI RFM-008 diagnostics initialized modId={}", MOD_ID);
    }

    private int help(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("[RIMS-UI] /rimsui apply | clear | status | chat || op: global-chat | global-sidebar | global-team | clear-global | reset"), false);
        return 1;
    }

    private boolean requireOperator(CommandSourceStack source) {
        if (source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) return true;
        source.sendFailure(Component.literal("[RIMS-UI] Operator permission (gamemaster) required for global mutation diagnostics."));
        return false;
    }

    private int apply(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ui.apply(player);
        source.sendSuccess(() -> Component.literal("[RIMS-UI] Applied per-viewer UI lease for " + player.getScoreboardName() + ". Watch actionbar/title/tab/sidebar/boss bar."), false);
        return 1;
    }
    private int clear(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ui.clearFor(player);
        source.sendSuccess(() -> Component.literal("[RIMS-UI] Cleared your per-viewer UI lease."), false);
        return 1;
    }
    private int status(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        String summary = ui.status(player);
        LOGGER.info("RIMS_UI status {}", summary);
        source.sendSuccess(() -> Component.literal("[RIMS-UI] " + summary), false);
        return 1;
    }
    private int chat(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        ui.sendDirectedChat(player);
        return 1;
    }
    private int globalChat(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!requireOperator(source)) return 0;
        ui.broadcastGlobalChat(source.getServer(), player);
        return 1;
    }
    private int globalSidebar(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!requireOperator(source)) return 0;
        ui.applyGlobalSidebar(player);
        source.sendSuccess(() -> Component.literal("[RIMS-UI] Requested vanilla global sidebar with label " + ui.labelFor(player) + "; observe BOTH clients."), false);
        return 1;
    }
    private int globalTeam(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!requireOperator(source)) return 0;
        ui.applyGlobalTeam(player);
        source.sendSuccess(() -> Component.literal("[RIMS-UI] Reassigned shared vanilla team prefix to " + ui.labelFor(player) + "; observe BOTH clients' Tab/name prefix."), false);
        return 1;
    }
    private int clearGlobal(CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!requireOperator(source)) return 0;
        ui.clearGlobalSidebar(player);
        ui.clearGlobalTeam(player);
        source.sendSuccess(() -> Component.literal("[RIMS-UI] Cleared global diagnostic sidebar and shared team for all viewers."), false);
        return 1;
    }
    private int reset(CommandSourceStack source) {
        if (!requireOperator(source)) return 0;
        ui.resetAll(source.getServer());
        source.sendSuccess(() -> Component.literal("[RIMS-UI] Reset all RFM-008 diagnostic UI leases, objectives and shared team."), false);
        return 1;
    }
}
