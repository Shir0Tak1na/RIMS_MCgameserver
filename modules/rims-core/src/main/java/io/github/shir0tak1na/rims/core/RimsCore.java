package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.api.RimsApiModule;
import io.github.shir0tak1na.rims.api.RimsIdentity;
import io.github.shir0tak1na.rims.api.match.MatchRosterView;
import io.github.shir0tak1na.rims.api.match.MatchState;
import io.github.shir0tak1na.rims.api.match.PubbAttackGate;
import io.github.shir0tak1na.rims.data.RimsDataModule;
import io.github.shir0tak1na.rims.api.item.RimsItemIdentification;
import io.github.shir0tak1na.rims.games.pubb.items.PubbInterferenceRules;
import io.github.shir0tak1na.rims.games.pubb.items.PubbInterferenceRules.Tool;
import io.github.shir0tak1na.rims.games.pubb.runtime.PubbInterferenceAdapter;
import io.github.shir0tak1na.rims.games.pubb.map.PubbMapBuild;
import io.github.shir0tak1na.rims.games.pubb.runtime.PubbRuntime;
import io.github.shir0tak1na.rims.data.item.AuthoringProblem;
import io.github.shir0tak1na.rims.data.loot.LootPackLoader;
import io.github.shir0tak1na.rims.services.item.RimsItemService;
import io.github.shir0tak1na.rims.services.loot.LootCatalogHost;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import java.util.ArrayList;
import java.util.Optional;
import io.github.shir0tak1na.rims.persistence.RimsPersistenceModule;
import io.github.shir0tak1na.rims.services.RimsServicesModule;
import java.io.IOException;
import java.nio.file.Path;
import java.util.List;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Sole Fabric composition entry point for RIMS. */
public final class RimsCore implements ModInitializer {
    public static final String MOD_ID = RimsIdentity.MOD_ID;
    private static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    /**
     * Players whose login happened during this tick, drained at its end.
     *
     * <p>Concurrent because {@code JOIN} can be delivered on the network thread while the drain runs on
     * the server thread; the player object is only read through the server on the server thread.</p>
     */
    private static final java.util.Queue<ServerPlayer> LOGIN_RETRIES =
            new java.util.concurrent.ConcurrentLinkedQueue<>();

    /**
     * The PUBB runtime of the current server run, {@code null} outside a run.
     *
     * <p>Owned by the composition root: created at {@code SERVER_STARTED}, closed at
     * {@code SERVER_STOPPING}. The interference adapter is registered once per JVM and reads this
     * through a supplier, so a reloaded server starts with a fresh runtime instead of the previous
     * world's projectile records (S2-B).</p>
     */
    private static PubbRuntime pubbRuntime;

    /** Lists packaged module markers. */
    public static List<String> moduleIds() {
        return List.of(
                RimsApiModule.moduleId(),
                RimsServicesModule.moduleId(),
                RimsPersistenceModule.moduleId(),
                RimsDataModule.moduleId()
        );
    }

    @Override
    public void onInitialize() {
        LOGGER.info("RIMS core initialized: modId={}, namespace={}, modules={}",
                MOD_ID, RimsIdentity.NAMESPACE, moduleIds());
        Path itemsDirectory = FabricLoader.getInstance().getConfigDir().resolve("rims").resolve("items");
        RimsItemHost host = new RimsItemHost(itemsDirectory);
        try {
            if (StarterItemPack.ensureInstalled(itemsDirectory)) {
                LOGGER.info("RIMS starter handwritten item files installed at {}; edit them freely or add more .json files", itemsDirectory);
            }
        } catch (IOException | IllegalStateException starterFailed) {
            LOGGER.error("RIMS starter item files could not be installed at {}: {}", itemsDirectory, starterFailed.getMessage());
        }
        Path lootDirectory = FabricLoader.getInstance().getConfigDir().resolve("rims").resolve("loot");
        LootCatalogHost lootHost = new LootCatalogHost(() -> loadLootReport(lootDirectory));
        try {
            if (LootStarterPack.ensureInstalled(lootDirectory)) {
                LOGGER.info("RIMS starter loot pool files installed at {}; edit them freely or add more .json files", lootDirectory);
            }
        } catch (IOException | IllegalStateException starterFailed) {
            LOGGER.error("RIMS starter loot files could not be installed at {}: {}", lootDirectory, starterFailed.getMessage());
        }
        RimsItemCommands.register(host);
        RimsLootCommands.register(lootHost);
        // The legacy #minecraft:tick datapack chain is owned by the mod-side scheduler now: the
        // chain ids stay identical, one ServerTickEvents.END_SERVER_TICK advances them all.
        RimsTickHost tickHost = RimsTickHost.withLegacyChains();
        ServerTickEvents.END_SERVER_TICK.register(server -> tickHost.advance());
        RimsTickCommands.register(tickHost);
        RimsFlowCommands.register(tickHost);
        RimsMatchCommands.register(tickHost, lootHost);
        // Death -> elimination: the legacy pubb:game/check.mcfunction rims_death branch, event driven.
        RimsEliminationService.install(tickHost);
        // Retry points for a restore a death or a reconnect interrupted: a dead participant cannot take
        // the saved state back, so the snapshot waits for the respawn, and a record left behind by an
        // offline participant is picked up again the moment they reconnect.
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) ->
                retryPendingRestore(tickHost, newPlayer));
        // JOIN fires while the player is being placed, before they are reachable through
        // PlayerList#getPlayerByName: a restore inside it answered "offline" for a player who was
        // standing right there, kept the record and never tried again. Scheduling is not enough either
        // - MinecraftServer#execute runs inline when it is already on the server thread, which JOIN is -
        // so the join is queued here and drained at the end of the tick, once the player is registered.
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            if (handler.player != null) {
                LOGIN_RETRIES.add(handler.player);
            }
        });
        // Rockets are vanilla arrows carrying a type tag; the hit is resolved here, once per projectile.
        ServerLivingEntityEvents.AFTER_DAMAGE.register((victim, source, baseDamage, damageTaken, blocked) -> {
            if (source.getDirectEntity() instanceof net.minecraft.world.entity.projectile.arrow.Arrow arrow) {
                PubbRocketHost.typeOf(arrow).ifPresent(type -> PubbRocketHost.impact(arrow, type,
                        arrow.getOwner() instanceof ServerPlayer shooter ? shooter : null));
            }
        });
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            if (entity instanceof net.minecraft.world.entity.projectile.arrow.Arrow arrow) {
                PubbRocketHost.typeOf(arrow).ifPresent(type -> PubbRocketHost.impact(arrow, type,
                        arrow.getOwner() instanceof ServerPlayer shooter ? shooter : null));
            }
        });
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            ServerPlayer joining;
            while ((joining = LOGIN_RETRIES.poll()) != null) {
                retryPendingRestore(tickHost, joining);
            }
            // One tick of the D3 map build, when one is running. The host logs completion itself.
            RimsMapBuildHost.tick(server);
            RimsZoneHost.tick(server);
            RimsBombHost.tick(server);
            RimsTrapHost.tick(server);
            advanceRoundLifecycle(server, tickHost);
        });
        // D-03: a participant who leaves the server during a live round is eliminated. The round must
        // not keep counting somebody who is not there, or the win rule waits for a player who will
        // never come back. Reconnecting does not undo it: the elimination is the round's verdict.
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) ->
                RimsEliminationService.disconnected(tickHost.matchOffice(), handler.player, server));
        RimsHudCommands.register(tickHost);
        LOGGER.info("[RIMS] tick scheduler mounted {} legacy chain(s) at interval 1, phase 0; {} at interval {}",
                RimsTickHost.CHAIN_IDS.size() - 1, RimsTickHost.HUD_CHAIN_ID, RimsTickHost.HUD_INTERVAL_TICKS);
        LOGGER.info("[RIMS] match flow state machine mounted on {}: state={} code={}",
                RimsTickHost.MATCH_FLOW_CHAIN_ID, tickHost.matchFlow().state(),
                tickHost.matchFlow().state().code());
        LOGGER.info("[RIMS] /pubbgame mounted (join|leave|start|go|build|rebuild|stop|eliminate|status); roster and mapgen v0 are command-driven only");
        LOGGER.info("[RIMS] death -> elimination mounted on ServerLivingEntityEvents.AFTER_DEATH,"
                + " respawn re-enforcement on ServerPlayerEvents.AFTER_RESPAWN");
        // The six interference weapons only fire between two alive participants standing in rims:arena
        // during a playing phase (state >= 4): the resolver checks the attacker, whose main hand is the
        // only thing it sees, and the predicate checks the victim the adapter was handed.
        PubbInterferenceAdapter.install(
                (attacker, stack) -> resolvePubbTool(host, tickHost, attacker, stack),
                attacker -> attackerAllowed(tickHost, attacker),
                target -> targetAllowed(tickHost, target),
                () -> pubbRuntime);
        // Vanilla item components are bound by the time SERVER_STARTED fires; never compile during onInitialize.
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            // Enchantments are a data-driven registry, so it only exists once the server is running.
            host.attachRegistries(server.registryAccess());
            host.reload();
            LootCatalogHost.ReloadResult loot = lootHost.reload();
            if (loot.accepted()) {
                LOGGER.info("[RIMS] loot catalogue published: generation={} pools={} hash={}",
                        loot.activeGeneration(), loot.activePools(), loot.contentHash());
            } else {
                LOGGER.warn("RIMS loot catalogue reload rejected: generation={}, pools={}, issues={}",
                        loot.activeGeneration(), loot.activePools(), loot.diagnostics());
            }
            // The bar belongs to one server run, so it is created here and refreshed by pubb:hud/tick.
            RimsHudHost hud = new RimsHudHost(tickHost.matchFlow(), tickHost.matchOffice().roster(),
                    () -> server.getPlayerList().getPlayers());
            tickHost.mountHud(hud);
            LOGGER.info("[RIMS] pubb HUD mounted on {}: interval={} phase={} title={}",
                    RimsTickHost.HUD_CHAIN_ID, RimsTickHost.HUD_INTERVAL_TICKS,
                    RimsTickHost.HUD_PHASE_OFFSET, hud.title());
            // The PUBB runtime belongs to this server run: a reloaded server gets a new one, never the
            // previous world's projectile records or session state (S2-B).
            pubbRuntime = PubbRuntime.start();
            LOGGER.info("[RIMS] PUBB runtime started: {}", pubbRuntime);
            // A map build belongs to one server run; a reloaded server never resumes the previous one.
            RimsMapBuildHost.cancel();
            RimsTrapHost.clear();
            // A fresh server instance starts from a clean round: the in-memory roster, the flow and the
            // restore guard of a reloaded server belong to the previous world (A-03).
            RimsArenaRestore.forgetInFlight();
            tickHost.matchOffice().reset();
            // The snapshot archive is per world: open it before anything can capture, so a record
            // written by an earlier run is available to the participant who reconnects after a crash.
            RimsArenaSnapshotArchive.LoadResult archive = RimsArenaService.openArchive(server);
            LOGGER.info("[RIMS] pre-arena snapshot archive {}: {}",
                    RimsArenaService.archivePath(), archive.describe());
            // Arena hygiene: one clean report per server run, and the spawn platform before players arrive.
            RimsArenaService.forgetLastReset();
            RimsArenaService.ensurePlatform(server);
            // Mapgen v0 is command driven: a new server run reports mapgen=idle until /pubbgame build.
            RimsMapgenService.forgetLastBuild();
        });
        // Drop every viewer before the world goes away, so a reloaded server never inherits the bar.
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
            RimsHudHost stopped = tickHost.unmountHud();
            if (stopped != null) {
                stopped.shutdown();
                LOGGER.info("[RIMS] pubb HUD removed from all players and unmounted");
            }
            // Nothing else gives a snapshot back once this process is gone: hand back what the store
            // still holds while the players are online and the levels still exist. This is a
            // mitigation for an ordinary stop, not persistence - an offline participant and a killed
            // process stay lost, which is what KNOWN_LIMITS.md records.
            RimsArenaService.restoreAllOnShutdown(server);
            // Whatever could not be handed back is already rewritten to the archive by the store's
            // change listener; the binding goes away with the world it belonged to.
            RimsArenaService.closeArchive();
            // Idempotent: a failed start may reach here without a runtime, and a second call is a no-op.
            if (pubbRuntime != null) {
                pubbRuntime.close();
                LOGGER.info("[RIMS] PUBB runtime closed");
                pubbRuntime = null;
            }
            RimsMapBuildHost.cancel();
        });
    }

    /* The service layer is Minecraft-free, so the host receives formatted authoring diagnostics from this adapter. */
    private static LootCatalogHost.LoadReport loadLootReport(Path lootDirectory) {
        LootPackLoader.LoadResult loaded = LootPackLoader.load(lootDirectory);
        List<String> diagnostics = new ArrayList<>();
        for (AuthoringProblem problem : loaded.problems()) diagnostics.add(problem.format());
        return new LootCatalogHost.LoadReport(loaded.pools(), loaded.counts(), loaded.modifiers(), diagnostics,
                loaded.filesRead());
    }

    /**
     * Hands a held pre-arena snapshot back after a respawn or a reconnect, while the round is not
     * being fought.
     *
     * <p>The round owns its participants: restoring one during {@link MatchState#RUNNING} or
     * {@link MatchState#DEATHMATCH} would pull a live participant out of the arena, so those phases
     * leave the record to the {@code /pubbgame stop} restore. Every other phase is idle or a
     * preparation, where a participant should not be holding arena state at all - which is exactly
     * the case a death screen blocked at {@code stop} and a reconnect left behind.</p>
     *
     * @param tickHost the tick host that owns the round flow and the roster
     * @param player the participant that just respawned or reconnected
     */
    /**
     * One tick of the round lifecycle that needs the world: the build-to-airdrop handover and the
     * legacy {@code game/join_match} re-registration.
     *
     * <p>{@link MatchState#BUILDING} waits for the D3 build: a finished build moves the round to
     * {@link MatchState#AIRDROP} (legacy {@code game/lobby_go}), a failed one drops it back to
     * {@link MatchState#IDLE} instead of leaving the round stuck. While a round is being fought, a
     * player who is already inside {@code rims:arena} in survival or adventure and is not on the
     * roster is registered as a participant, so they can die and count towards the survivors.</p>
     *
     * @param server the running server
     * @param tickHost the tick host that owns the round
     */
    private static void advanceRoundLifecycle(MinecraftServer server, RimsTickHost tickHost) {
        RimsMatchOffice office = tickHost.matchOffice();
        MatchState state = office.flow().state();
        if (state == MatchState.BUILDING) {
            Optional<PubbMapBuild> build = RimsMapBuildHost.current();
            if (build.isEmpty()) {
                return;
            }
            if (build.get().done()) {
                office.lobbyGo().ifPresent(reason ->
                        LOGGER.warn("[RIMS] airdrop rejected after the build: {}", reason));
                RimsMapBuildHost.cancel();
                LOGGER.info("[RIMS] map build done: the round moves to AIRDROP");
            } else if (build.get().failed()) {
                office.abort("map build failed");
                RimsMapBuildHost.cancel();
                LOGGER.warn("[RIMS] map build failed: the round is back at IDLE");
            }
            return;
        }
        if (state == MatchState.RUNNING || state == MatchState.FINAL || state == MatchState.DEATHMATCH) {
            admitArenaLatecomers(server, office);
        }
    }

    /**
     * Registers the players of a running round who are inside the arena but not on the roster.
     *
     * <p>Spectators and creative players stay out on purpose: they are the audience the legacy
     * excluded with its survival/adventure filters, and counting them would break the survivor
     * count and the victory rule.</p>
     */
    private static void admitArenaLatecomers(MinecraftServer server, RimsMatchOffice office) {
        Optional<ServerLevel> arena = RimsArenaService.arena(server);
        if (arena.isEmpty()) {
            return;
        }
        for (ServerPlayer player : arena.get().players()) {
            if (player.isSpectator() || player.isCreative()) {
                continue;
            }
            String id = RimsParticipantIds.of(player);
            if (office.admitMidRound(id)) {
                LOGGER.info("[RIMS] mid-round registration: {}", id);
            }
        }
    }

    private static void retryPendingRestore(RimsTickHost tickHost, ServerPlayer player) {
        if (player == null) {
            return;
        }
        MatchState state = tickHost.matchOffice().flow().state();
        if (state == MatchState.RUNNING || state == MatchState.DEATHMATCH) {
            return;
        }
        if (!RimsArenaService.hasSnapshot(player)) {
            return;
        }
        RimsArenaService.restoreIfPending(player.level().getServer(), player);
    }

    /**
     * Attacker half of the interference gate: a tool is only recognised when the swing happens inside a
     * running round, by a participant the roster still counts alive, inside {@code rims:arena}.
     *
     * <p>Every other case answers {@link Optional#empty()}: a lobby swing, a hit from an eliminated
     * spectator and a hit in any other dimension are plain hits, never an interference effect. The
     * refusal is silent - the item keeps working as an ordinary sword or bow.</p>
     *
     * @param host the item service that maps a stack to an authored RIMS item
     * @param tickHost the tick host that owns the round flow and the roster
     * @param attacker the player that swung
     * @param stack the attacker main hand
     * @return the weapon to apply, or empty when the gate or the item table refuses
     */
    private static Optional<Tool> resolvePubbTool(RimsItemHost host, RimsTickHost tickHost,
            ServerPlayer attacker, ItemStack stack) {
        if (!attackerAllowed(tickHost, attacker)) {
            return Optional.empty();
        }
        Optional<RimsItemService> service = host.current();
        if (service.isEmpty()) return Optional.empty();
        RimsItemIdentification identification = service.get().identify(stack);
        if (!(identification instanceof RimsItemIdentification.Valid valid)) return Optional.empty();
        return PubbInterferenceRules.fromItemId(valid.item().id().asString());
    }

    /**
     * Attacker half of the interference gate, in one place.
     *
     * <p>Asked twice per hit: before the tool is resolved (a lobby swing never becomes an effect, and a
     * projectile is only recorded when its shooter was a live participant at fire time) and again when
     * the damage lands, so an arrow whose shooter was eliminated, quit or left the arena in between is
     * a plain hit.</p>
     *
     * @param tickHost the tick host that owns the round flow and the roster
     * @param attacker the player that swung or fired
     * @return {@code true} when that player may use an interference weapon right now
     */
    private static boolean attackerAllowed(RimsTickHost tickHost, ServerPlayer attacker) {
        String id = RimsParticipantIds.of(attacker);
        MatchRosterView roster = tickHost.matchOffice().roster();
        return PubbAttackGate.attackerAllowed(tickHost.matchOffice().flow().state(),
                roster.isParticipant(id), roster.isAlive(id), RimsArenaService.inArena(attacker));
    }

    /**
     * Victim half of the same gate: only a live participant inside {@code rims:arena} during a playing
     * phase may be polluted, eroded, shuffled, disarmed or corrupted.
     *
     * @param tickHost the tick host that owns the round flow and the roster
     * @param target the player that was hit
     * @return {@code true} when the adapter may apply a tool to that victim
     */
    private static boolean targetAllowed(RimsTickHost tickHost, ServerPlayer target) {
        String id = RimsParticipantIds.of(target);
        RimsMatchOffice office = tickHost.matchOffice();
        MatchRosterView roster = office.roster();
        return PubbAttackGate.targetAllowed(office.flow().state(),
                roster.isParticipant(id), roster.isAlive(id), RimsArenaService.inArena(target));
    }
}
