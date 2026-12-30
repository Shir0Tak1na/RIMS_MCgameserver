package io.github.shir0tak1na.rims.spike.recovery;

import com.mojang.serialization.Codec;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.network.chat.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Diagnostic entrypoint for the isolated RFM-007 experiment. Never bundled into production. */
public final class RimsRecoverySpikeMod implements ModInitializer {
    public static final String MOD_ID = "rims-rfm007-spike";
    private static final Logger LOGGER = LoggerFactory.getLogger("rims-rfm007");

    /** Persistent in-player marker: saved atomically with the rest of this player's NBT; copied on death for testing. */
    public static final AttachmentType<String> RECOVERY_MARKER = AttachmentRegistry.<String>create(
            Identifier.fromNamespaceAndPath(MOD_ID, "recovery_marker"),
            builder -> builder.persistent(Codec.STRING).copyOnDeath());

    private volatile MinecraftServer server;
    private volatile FileRecoveryStore store;
    private volatile ExecutorService ioExecutor;
    private volatile RecoveryService service;

    @Override public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> RimsRecoveryCommands.register(dispatcher, this));
        ServerLifecycleEvents.SERVER_STARTED.register(this::onServerStarted);
        ServerLifecycleEvents.SERVER_STOPPING.register(this::onServerStopping);
        ServerPlayerEvents.JOIN.register(this::onPlayerJoin);
        ServerPlayerEvents.AFTER_RESPAWN.register(this::afterRespawn);
        LOGGER.info("RIMS_RECOVERY onInitialize markerAttachment={} persistent={} copyOnDeath={}", RECOVERY_MARKER.identifier(), RECOVERY_MARKER.isPersistent(), RECOVERY_MARKER.copyOnDeath());
    }

    private void onServerStarted(MinecraftServer runningServer) {
        this.server = runningServer;
        Path directory = FabricLoader.getInstance().getConfigDir().resolve("rims").resolve("rfm007").resolve("recovery-records");
        this.store = new FileRecoveryStore(directory);
        this.ioExecutor = Executors.newSingleThreadExecutor(task -> {
            Thread thread = new Thread(task, "rims-rfm007-io");
            thread.setDaemon(true);
            return thread;
        });
        this.service = new RecoveryService(store, ioExecutor, runningServer::execute,
                () -> { if (!runningServer.isSameThread()) throw new IllegalStateException("RFM-007 state machine invoked off the server thread"); },
                System::currentTimeMillis, UUID::randomUUID);
        LOGGER.info("RIMS_RECOVERY ready store={} serverThread={} markerAttachment={}", directory, Thread.currentThread().getName(), RECOVERY_MARKER.identifier());
    }

    private void onServerStopping(MinecraftServer stoppingServer) {
        ExecutorService io = this.ioExecutor;
        if (io != null) io.shutdownNow();
        LOGGER.info("RIMS_RECOVERY stopping ioExecutorShutdown={}", io != null);
    }

    private void onPlayerJoin(ServerPlayer player) {
        RecoveryService active = this.service;
        MinecraftServer runningServer = this.server;
        if (active == null || runningServer == null) return;
        RecoveryOutcome outcome = active.recoverOnServerThread(new FabricPlayerRecoveryPort(runningServer, player));
        LOGGER.info("RIMS_RECOVERY join_result player={} status={} recordId={} markerPresent={} detail={} state=[{}]",
                player.getScoreboardName(), outcome.status(), outcome.recordId(), outcome.markerPresent(), outcome.detail(), FabricPlayerRecoveryPort.describe(player));
        if (!player.hasDisconnected()) player.sendSystemMessage(Component.literal("[RIMS-RECOVERY] " + outcome.status() + (outcome.detail().isBlank() ? "" : ": " + outcome.detail())));
    }

    private void afterRespawn(ServerPlayer oldPlayer, ServerPlayer newPlayer, boolean alive) {
        LOGGER.info("RIMS_RECOVERY respawn old={} alive={} oldMarker={} newMarker={} newState=[{}]", oldPlayer.getScoreboardName(), alive, oldPlayer.getAttached(RECOVERY_MARKER), newPlayer.getAttached(RECOVERY_MARKER), FabricPlayerRecoveryPort.describe(newPlayer));
    }

    RecoveryService service() { return service; }
    FileRecoveryStore store() { return store; }
    MinecraftServer server() { return server; }

    static String byteCount(Path path) {
        try { return Files.exists(path) ? Long.toString(Files.size(path)) : "missing"; } catch (IOException unavailable) { return "unreadable"; }
    }
}
