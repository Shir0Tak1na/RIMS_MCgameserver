package io.github.shir0tak1na.rims.spike.rollback;

import static net.minecraft.commands.Commands.literal;

import java.nio.file.Files;
import java.util.List;
import java.util.Optional;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.permissions.Permissions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Isolated RFM-011 experiment: one fixed small region in the overworld, explicit operator commands only. */
public final class RimsRollbackSpikeMod implements ModInitializer {
    public static final String MOD_ID = "rims-rfm011-spike";
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    static final String LABEL = "arena-a";
    static final RollbackRegion REGION = RollbackRegion.of(new CellKey(1600, 100, 1600), 8, 5, 8);
    private RollbackSnapshot snapshot;
    private boolean restoredFromDisk;

    @Override public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> dispatcher.register(literal("rimsrollback")
                .then(literal("arm").executes(context -> arm(context.getSource())))
                .then(literal("status").executes(context -> status(context.getSource())))
                .then(literal("diff").executes(context -> diff(context.getSource())))
                .then(literal("verify").executes(context -> verify(context.getSource())))
                .then(literal("reset").executes(context -> reset(context.getSource())))));
    }

    private int arm(CommandSourceStack source) {
        if (!permitted(source)) return 0;
        try {
            MinecraftServer server = source.getServer();
            RollbackSnapshot created = RollbackWorld.arm(server.overworld(), REGION, LABEL);
            RollbackSnapshotStore.write(server, created);
            snapshot = created; restoredFromDisk = false;
            LOGGER.info("RIMS_ROLLBACK arm label={} region={} volume={} digest={} persisted=true", LABEL, REGION, REGION.volume(), created.digest());
            source.sendSuccess(() -> Component.literal("[RIMS-ROLLBACK] armed " + LABEL + " digest=" + created.digest()), false);
            return 1;
        } catch (RuntimeException e) { return fail(source, "arm", e); }
    }

    private int status(CommandSourceStack source) {
        if (!permitted(source)) return 0;
        try {
            MinecraftServer server = source.getServer();
            RollbackSnapshot current = obtain(server, false);
            boolean filePresent = Files.isRegularFile(RollbackSnapshotStore.path(server));
            if (current == null) {
                LOGGER.info("RIMS_ROLLBACK status loaded=false persisted={} commandRegion={}", filePresent, REGION);
                source.sendSuccess(() -> Component.literal("[RIMS-ROLLBACK] no baseline loaded"), false);
                return 1;
            }
            LOGGER.info("RIMS_ROLLBACK status loaded=true restoredFromDisk={} label={} region={} volume={} digest={} persisted={}", restoredFromDisk, current.label(), current.region(), current.region().volume(), current.digest(), filePresent);
            source.sendSuccess(() -> Component.literal("[RIMS-ROLLBACK] " + current.label() + " digest=" + current.digest() + " loaded"), false);
            return 1;
        } catch (RuntimeException e) { return fail(source, "status", e); }
    }

    private int diff(CommandSourceStack source) {
        if (!permitted(source)) return 0;
        try {
            RollbackSnapshot current = require(source);
            List<CellKey> changed = RollbackWorld.diff(current, source.getServer().overworld());
            LOGGER.info("RIMS_ROLLBACK diff label={} changed={} keys={}", current.label(), changed.size(), describeKeys(changed));
            source.sendSuccess(() -> Component.literal("[RIMS-ROLLBACK] changed=" + changed.size()), false);
            return 1;
        } catch (RuntimeException e) { return fail(source, "diff", e); }
    }

    private int verify(CommandSourceStack source) {
        if (!permitted(source)) return 0;
        try {
            RollbackSnapshot current = require(source);
            List<CellKey> changed = RollbackWorld.diff(current, source.getServer().overworld());
            LOGGER.info("RIMS_ROLLBACK verify label={} digest={} intact={} changed={}", current.label(), current.digest(), changed.isEmpty(), changed.size());
            source.sendSuccess(() -> Component.literal("[RIMS-ROLLBACK] intact=" + changed.isEmpty() + " changed=" + changed.size()), false);
            return 1;
        } catch (RuntimeException e) { return fail(source, "verify", e); }
    }

    private int reset(CommandSourceStack source) {
        if (!permitted(source)) return 0;
        try {
            RollbackSnapshot current = require(source);
            ServerLevel level = source.getServer().overworld();
            RollbackWorld.ResetReport report = RollbackWorld.reset(current, level);
            LOGGER.info("RIMS_ROLLBACK reset label={} digest={} changedBefore={} restored={} remaining={} verified=true", current.label(), current.digest(), report.changedBefore(), report.attempted(), report.remaining().size());
            source.sendSuccess(() -> Component.literal("[RIMS-ROLLBACK] reset changed=" + report.attempted() + " verified=true"), false);
            return 1;
        } catch (RuntimeException e) { return fail(source, "reset", e); }
    }

    private RollbackSnapshot require(CommandSourceStack source) {
        RollbackSnapshot current = obtain(source.getServer(), true);
        if (current == null) throw new IllegalStateException("ROLLBACK_BASELINE_MISSING");
        return current;
    }

    private RollbackSnapshot obtain(MinecraftServer server, boolean allowFileLoad) {
        if (snapshot != null) return snapshot;
        if (!allowFileLoad) return null;
        Optional<RollbackSnapshot> loaded = RollbackSnapshotStore.read(server);
        if (loaded.isEmpty()) return null;
        snapshot = loaded.get(); restoredFromDisk = true;
        return snapshot;
    }

    private static boolean permitted(CommandSourceStack source) {
        if (source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) return true;
        LOGGER.warn("RIMS_ROLLBACK denied reason=permission");
        source.sendFailure(Component.literal("[RIMS-ROLLBACK] Requires gamemaster command permission (op level 2)."));
        return false;
    }

    private static int fail(CommandSourceStack source, String operation, RuntimeException e) {
        LOGGER.error("RIMS_ROLLBACK error op={} type={} message={}", operation, e.getClass().getSimpleName(), String.valueOf(e.getMessage()));
        source.sendFailure(Component.literal("[RIMS-ROLLBACK] " + operation + " failed: " + e.getMessage()));
        return 0;
    }

    private static String describeKeys(List<CellKey> keys) {
        StringBuilder out = new StringBuilder("[");
        int limit = Math.min(keys.size(), 12);
        for (int i = 0; i < limit; i++) {
            if (i > 0) out.append(';');
            CellKey key = keys.get(i);
            out.append(key.x()).append(',').append(key.y()).append(',').append(key.z());
        }
        if (keys.size() > limit) out.append(";...+").append(keys.size() - limit);
        return out.append(']').toString();
    }
}
