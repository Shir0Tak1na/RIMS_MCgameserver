package io.github.shir0tak1na.rims.spike.recovery;

import static net.minecraft.commands.Commands.literal;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.List;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Operator diagnostics for the isolated RFM-007 experiment. Not registered by production. */
final class RimsRecoveryCommands {
    private static final Logger LOGGER = LoggerFactory.getLogger("rims-rfm007");
    private RimsRecoveryCommands() {}

    static void register(CommandDispatcher<CommandSourceStack> dispatcher, RimsRecoverySpikeMod mod) {
        dispatcher.register(literal("rimsrecover")
                .executes(context -> help(context.getSource()))
                .then(literal("status").executes(context -> status(mod, context.getSource())))
                .then(literal("begin").executes(context -> begin(mod, context.getSource(), "rims:rfm007/manual")))
                .then(literal("recover").executes(context -> recover(mod, context.getSource())))
                .then(literal("save").executes(context -> save(mod, context.getSource())))
                .then(literal("records").executes(context -> records(mod, context.getSource()))));
    }

    private static int help(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("[RIMS-RECOVERY] /rimsrecover status | begin | recover | save | records"), false);
        return 1;
    }

    private static boolean requireOperator(CommandSourceStack source) {
        if (source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) return true;
        source.sendFailure(Component.literal("[RIMS-RECOVERY] This spike command requires gamemaster permission (op level 2)."));
        return false;
    }

    private static int status(RimsRecoverySpikeMod mod, CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        FabricPlayerRecoveryPort port = new FabricPlayerRecoveryPort(mod.server(), player);
        String marker = port.readMarker();
        String text = "[RIMS-RECOVERY] marker=" + (marker == null ? "<none>" : marker) + " state=[" + port.summary() + "]";
        LOGGER.info("command_status player={} {}", player.getScoreboardName(), text);
        source.sendSuccess(() -> Component.literal(text), false);
        return 1;
    }

    private static int begin(RimsRecoverySpikeMod mod, CommandSourceStack source, String instance) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!requireOperator(source)) return 0;
        RecoveryService service = mod.service();
        if (service == null) { source.sendFailure(Component.literal("[RIMS-RECOVERY] Service not started.")); return 0; }
        FabricPlayerRecoveryPort port = new FabricPlayerRecoveryPort(mod.server(), player);
        LOGGER.info("command_begin player={} instance={} state=[{}]", player.getScoreboardName(), instance, port.summary());
        service.beginAsync(port, instance).whenComplete((result, failure) -> {
            if (failure != null) {
                LOGGER.error("RIMS_RECOVERY begin_failed player={} error={}", player.getScoreboardName(), failure.toString());
                if (!player.hasDisconnected()) player.sendSystemMessage(Component.literal("[RIMS-RECOVERY] begin failed: " + failure));
                return;
            }
            LOGGER.info("RIMS_RECOVERY begin_result player={} recordId={} status={} detail={} state=[{}]", player.getScoreboardName(), result.recordId(), result.status(), result.detail(), FabricPlayerRecoveryPort.describe(player));
            if (!player.hasDisconnected()) player.sendSystemMessage(Component.literal("[RIMS-RECOVERY] " + result.status() + " record=" + result.recordId() + " :: " + result.detail()));
        });
        return 1;
    }

    private static int recover(RimsRecoverySpikeMod mod, CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!requireOperator(source)) return 0;
        RecoveryService service = mod.service();
        if (service == null) { source.sendFailure(Component.literal("[RIMS-RECOVERY] Service not started.")); return 0; }
        RecoveryOutcome outcome = service.recoverOnServerThread(new FabricPlayerRecoveryPort(mod.server(), player));
        LOGGER.info("command_recover player={} status={} recordId={} markerPresent={} detail={} state=[{}]", player.getScoreboardName(), outcome.status(), outcome.recordId(), outcome.markerPresent(), outcome.detail(), FabricPlayerRecoveryPort.describe(player));
        if (!player.hasDisconnected()) player.sendSystemMessage(Component.literal("[RIMS-RECOVERY] " + outcome.status() + (outcome.detail().isBlank() ? "" : " :: " + outcome.detail())));
        return outcome.restored() ? 1 : 0;
    }

    private static int save(RimsRecoverySpikeMod mod, CommandSourceStack source) throws CommandSyntaxException {
        ServerPlayer player = source.getPlayerOrException();
        if (!requireOperator(source)) return 0;
        try {
            new FabricPlayerRecoveryPort(mod.server(), player).saveNow();
            LOGGER.info("command_save player={} result=OK", player.getScoreboardName());
            source.sendSuccess(() -> Component.literal("[RIMS-RECOVERY] Saved player and world."), false);
            return 1;
        } catch (Exception failure) {
            LOGGER.error("command_save player={} result=FAILED error={}", player.getScoreboardName(), failure.toString());
            source.sendFailure(Component.literal("[RIMS-RECOVERY] Save failed: " + failure));
            return 0;
        }
    }

    private static int records(RimsRecoverySpikeMod mod, CommandSourceStack source) {
        if (!requireOperator(source)) return 0;
        FileRecoveryStore store = mod.store();
        if (store == null) { source.sendFailure(Component.literal("[RIMS-RECOVERY] Store not started.")); return 0; }
        List<RecoveryRecord> records;
        try { records = store.list(); } catch (Exception failure) {
            LOGGER.error("command_records error={}", failure.toString());
            source.sendFailure(Component.literal("[RIMS-RECOVERY] Could not list records: " + failure));
            return 0;
        }
        LOGGER.info("command_records count={} store={}", records.size(), store.directory());
        source.sendSuccess(() -> Component.literal("[RIMS-RECOVERY] Records=" + records.size() + " store=" + store.directory()), false);
        for (RecoveryRecord record : records) {
            String line = "[RIMS-RECOVERY]   " + record.recordId() + " player=" + record.playerId() + " instance=" + record.instanceId() + " phase=" + record.phase() + " attempts=" + record.restoreAttempts() + " payload=" + record.payload().length + "B sha256=" + record.payloadSha256() + (record.lastError().isBlank() ? "" : " error=" + record.lastError());
            LOGGER.info("command_record {}", line);
            source.sendSuccess(() -> Component.literal(line), false);
        }
        return Math.max(1, records.size());
    }
}
