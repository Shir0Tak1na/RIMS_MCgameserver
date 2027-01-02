package io.github.shir0tak1na.rims.core;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import io.github.shir0tak1na.rims.api.match.MatchRosterView;
import io.github.shir0tak1na.rims.api.match.MatchState;
import io.github.shir0tak1na.rims.games.pubb.loot.PubbLootDistributor;
import io.github.shir0tak1na.rims.games.pubb.loot.PubbLootRecipes;
import io.github.shir0tak1na.rims.games.pubb.rocket.PubbRocketRules;
import io.github.shir0tak1na.rims.games.pubb.trap.PubbTrapRules;
import io.github.shir0tak1na.rims.games.pubb.zone.PubbZonePlan;
import java.util.List;
import java.util.Optional;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * {@code /pubbgame}: the command surface of the minimal PUBB round orchestration.
 *
 * <p>The legacy datapack opened a round from scoreboards written by the lobby and by signs, and the
 * migrated slices still own none of the map generation and airdrop; the only world this command owns
 * is the single pre-created arena dimension behind {@link RimsArenaService}. This command therefore
 * drives the whole round by hand: participants register themselves, an operator starts the round,
 * enters it, eliminates players and stops it. Every transition goes through {@link RimsMatchOffice},
 * so the state machine and the roster stay in step.</p>
 *
 * <p>Three subcommands also move players: {@code join} drops the registering player into the arena,
 * {@code go} drops every still-alive participant there, and {@code status} reports whether the arena
 * dimension is loaded, how many participants are currently inside it and the most recent arena
 * clean-up. {@code stop} also runs the clean-up, so a round ends on the same world state it started
 * from.</p>
 *
 * <p>{@code build} is the mapgen v0 entry point: it drops whatever the four legacy colour templates
 * still need into the arena through {@link RimsMapgenService} and echoes
 * {@code state= placed= skipped= failed= blocks=}; after a degraded pass it retries only the failed
 * slots. {@code rebuild} places all four again and overwrites what is already there. {@code status}
 * also reports {@code mapgen=<idle|built|degraded> (<placed>/4)} on its own line.</p>
 *
 * <p>Subcommands that change the round or the world - {@code start}, {@code go}, {@code stop},
 * {@code eliminate}, {@code build}, {@code rebuild} -
 * check {@link Permissions#COMMANDS_GAMEMASTER} inside the handler, exactly like
 * {@link RimsItemCommands#reload}: the dispatcher metadata of this Minecraft version accepts only
 * vanilla permission checks, so no Brigadier requirement is declared. {@code join}, {@code leave},
 * {@code status} and the bare command stay open to every source. {@code eliminate} takes the vanilla
 * {@link EntityArgument#player()} selector, so the dispatcher resolves and validates the target and
 * this class never parses a player name itself; no string argument type is used.</p>
 *
 * <p>Elimination is no longer command-only: a real death and {@code /pubbgame eliminate} both run
 * {@link RimsEliminationChain} through {@link RimsEliminationService}, so the roster change, the
 * spectator switch, the arena spectator spawn, the broadcast and the remembered last elimination
 * happen exactly once per participant on either path, and {@code /pubbgame status} cannot tell the
 * two apart. {@code /pubbgame leave} reaches the same chain through
 * {@link RimsMatchOffice#leave(String, RimsEliminationEffects)} once the round is running, because
 * walking out of a live round is an elimination; before the round it keeps the plain sign-up
 * semantics. The subcommand handlers only forward: every phase decision is made in the office.</p>
 */
final class RimsMatchCommands {
    private static final Logger LOGGER = LoggerFactory.getLogger(RimsCore.MOD_ID);

    private RimsMatchCommands() {
    }

    static void register(RimsTickHost host, io.github.shir0tak1na.rims.services.loot.LootCatalogHost loot) {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, selection) ->
                dispatcher.register(literal("pubbgame")
                        .executes(context -> status(host, context.getSource()))
                        .then(literal("join")
                                .executes(context -> join(host, context.getSource())))
                        .then(literal("leave")
                                .executes(context -> leave(host, context.getSource())))
                        .then(literal("start")
                                .executes(context -> start(host, context.getSource())))
                        .then(literal("go")
                                .executes(context -> go(host, context.getSource())))
                        .then(literal("build")
                                .executes(context -> build(context.getSource())))
                        .then(literal("rebuild")
                                .executes(context -> rebuild(context.getSource())))
                        .then(literal("stop")
                                .executes(context -> stop(host, context.getSource())))
                        .then(literal("status")
                                .executes(context -> status(host, context.getSource())))
                        .then(literal("eliminate")
                                .then(argument("player", EntityArgument.player())
                                        .executes(context -> eliminate(host, context.getSource(),
                                                EntityArgument.getPlayer(context, "player")))))
                        .then(literal("map")
                                .executes(context -> map(context.getSource(),
                                        System.nanoTime() % 1_000_000L)))
                        .then(literal("mapstatus")
                                .executes(context -> mapStatus(context.getSource())))
                        .then(literal("mapcancel")
                                .executes(context -> mapCancel(host, context.getSource())))
                        .then(literal("loot")
                                .executes(context -> loot(loot, context.getSource())))
                        .then(literal("lootall")
                                .executes(context -> lootAll(loot, context.getSource())))
                        .then(literal("border")
                                .executes(context -> border(context.getSource(), 1)))
                        .then(literal("border2")
                                .executes(context -> border(context.getSource(), 2)))
                        .then(literal("border3")
                                .executes(context -> border(context.getSource(), 3)))
                        .then(literal("border4")
                                .executes(context -> border(context.getSource(), 4)))
                        .then(literal("border5")
                                .executes(context -> border(context.getSource(), 5)))
                        .then(literal("borderreset")
                                .executes(context -> borderReset(context.getSource())))
                        .then(literal("ring1")
                                .executes(context -> ring(context.getSource(), 1)))
                        .then(literal("ring2")
                                .executes(context -> ring(context.getSource(), 2)))
                        .then(literal("ring3")
                                .executes(context -> ring(context.getSource(), 3)))
                        .then(literal("ring4")
                                .executes(context -> ring(context.getSource(), 4)))
                        .then(literal("ring5")
                                .executes(context -> ring(context.getSource(), 5)))
                        .then(literal("zone")
                                .executes(context -> zone(context.getSource())))
                        .then(literal("zonestop")
                                .executes(context -> zoneStop(context.getSource())))
                        .then(literal("zonestatus")
                                .executes(context -> zoneStatus(context.getSource())))
                        .then(literal("bomb")
                                .executes(context -> bomb(context.getSource())))
                        .then(literal("final")
                                .executes(context -> finalDrop(context.getSource())))
                        .then(literal("drops")
                                .executes(context -> drops(context.getSource())))
                        .then(literal("rocket1")
                                .executes(context -> rocket(context.getSource(), 0)))
                        .then(literal("rocket2")
                                .executes(context -> rocket(context.getSource(), 1)))
                        .then(literal("rocket3")
                                .executes(context -> rocket(context.getSource(), 2)))
                        .then(literal("rocket4")
                                .executes(context -> rocket(context.getSource(), 3)))
                        .then(literal("rocket5")
                                .executes(context -> rocket(context.getSource(), 4)))
                        .then(literal("rocket6")
                                .executes(context -> rocket(context.getSource(), 5)))
                        .then(literal("rocket7")
                                .executes(context -> rocket(context.getSource(), 6)))
                        .then(literal("trap1")
                                .executes(context -> trap(context.getSource(), 0)))
                        .then(literal("trap2")
                                .executes(context -> trap(context.getSource(), 1)))
                        .then(literal("trap3")
                                .executes(context -> trap(context.getSource(), 2)))
                        .then(literal("trap4")
                                .executes(context -> trap(context.getSource(), 3)))));
    }

    /**
     * {@code /pubbgame loot}: one random-tier container at the arena centre.
     *
     * @param loot the published catalogue the container draws from
     * @param source the command source
     * @return {@code 1} when a container was placed
     */
    private static int loot(io.github.shir0tak1na.rims.services.loot.LootCatalogHost loot,
            CommandSourceStack source) {
        if (!requireGamemaster(source, "loot")) {
            return 0;
        }
        long seed = System.nanoTime() % 1_000_000L;
        PubbLootRecipes.Tier tier = PubbLootDistributor.startTier(seed, 60, 90);
        return placeLoot(loot, source, 0, 0, tier, seed);
    }

    /**
     * {@code /pubbgame lootall}: one container of every ground tier, west to east.
     *
     * @param loot the published catalogue the containers draw from
     * @param source the command source
     * @return {@code 1} when all three were placed
     */
    private static int lootAll(io.github.shir0tak1na.rims.services.loot.LootCatalogHost loot,
            CommandSourceStack source) {
        if (!requireGamemaster(source, "lootall")) {
            return 0;
        }
        int placed = 0;
        PubbLootRecipes.Tier[] tiers = PubbLootRecipes.Tier.values();
        for (int index = 0; index < tiers.length; index++) {
            placed += placeLoot(loot, source, index * 4, 0, tiers[index], 100L + index);
        }
        return placed == tiers.length ? 1 : 0;
    }

    /**
     * {@code /pubbgame border..border5}: applies one zone tier's ring as the arena world border.
     *
     * @param source the command source
     * @param tier the zone tier, 1..5
     * @return {@code 1} when the border was set
     */
    private static int border(CommandSourceStack source, int tier) {
        if (!requireGamemaster(source, "border")) {
            return 0;
        }
        Optional<ServerLevel> arena = RimsArenaService.arena(source.getServer());
        if (arena.isEmpty()) {
            source.sendFailure(RimsFeedback.failure(RimsMatchFormat.mapArenaMissing()));
            return 0;
        }
        PubbZoneBorder.applyTier(arena.get(), tier);
        int size = PubbZonePlan.targetSizeMilli(tier) / PubbZonePlan.MILLI;
        source.sendSuccess(() -> RimsFeedback.success(RimsMatchFormat.borderSet(tier, size)), true);
        return 1;
    }

    /**
     * {@code /pubbgame rocket1..rocket7}: fires one rocket from the calling player.
     *
     * @param source the command source, which must be a player
     * @param index the rocket, in {@link PubbRocketRules.Type} order
     * @return {@code 1} when a rocket was fired
     */
    private static int rocket(CommandSourceStack source, int index) {
        if (!requireGamemaster(source, "rocket")) {
            return 0;
        }
        PubbRocketRules.Type type = PubbRocketRules.Type.values()[index];
        if (source.getPlayer() == null) {
            source.sendFailure(RimsFeedback.failure(RimsMatchFormat.rocketNeedsPlayer()));
            return 0;
        }
        if (PubbRocketHost.fire(source.getPlayer(), type).isEmpty()) {
            source.sendFailure(RimsFeedback.failure(RimsMatchFormat.rocketNeedsPlayer()));
            return 0;
        }
        source.sendSuccess(() -> RimsFeedback.success(RimsMatchFormat.rocketFired(type.itemId())), true);
        return 1;
    }

    /**
     * {@code /pubbgame trap1..trap4}: places one trap at the calling player's feet.
     *
     * @param source the command source, which must be a player
     * @param index the trap, in {@link PubbTrapRules.Type} order
     * @return {@code 1} when the trap was placed
     */
    private static int trap(CommandSourceStack source, int index) {
        if (!requireGamemaster(source, "trap")) {
            return 0;
        }
        if (source.getPlayer() == null) {
            source.sendFailure(RimsFeedback.failure(RimsMatchFormat.rocketNeedsPlayer()));
            return 0;
        }
        PubbTrapRules.Type type = PubbTrapRules.Type.values()[index];
        RimsTrapHost.place(source.getPlayer(), type);
        source.sendSuccess(() -> RimsFeedback.success(RimsMatchFormat.trapPlaced(type.itemId())), true);
        return 1;
    }

    /** {@code /pubbgame bomb}: plans one bombardment against the current ring. */
    private static int bomb(CommandSourceStack source) {
        if (!requireGamemaster(source, "bomb")) {
            return 0;
        }
        long seed = System.nanoTime() % 1_000_000L;
        boolean planned = RimsBombHost.startBomb(source.getServer(), seed);
        source.sendSuccess(() -> RimsFeedback.success(RimsMatchFormat.bombPlanned(planned)), true);
        return planned ? 1 : 0;
    }

    /** {@code /pubbgame final}: starts the whole-map final airdrop. */
    private static int finalDrop(CommandSourceStack source) {
        if (!requireGamemaster(source, "final")) {
            return 0;
        }
        if (!RimsBombHost.startFinal(source.getServer(), System.nanoTime() % 1_000_000L)) {
            source.sendFailure(RimsFeedback.failure(RimsMatchFormat.mapArenaMissing()));
            return 0;
        }
        source.sendSuccess(() -> RimsFeedback.success(RimsMatchFormat.finalStarted()), true);
        return 1;
    }

    /** {@code /pubbgame drops}: the status of both drop systems. */
    private static int drops(CommandSourceStack source) {
        String status = RimsBombHost.status();
        source.sendSuccess(() -> RimsFeedback.detail(RimsMatchFormat.mapStatus(status)), false);
        return 1;
    }

    /** {@code /pubbgame zone}: starts the ring timeline, damage and particle display. */
    private static int zone(CommandSourceStack source) {
        if (!requireGamemaster(source, "zone")) {
            return 0;
        }
        long seed = System.nanoTime() % 1_000_000L;
        if (RimsZoneHost.start(source.getServer(), seed).isEmpty()) {
            source.sendFailure(RimsFeedback.failure(RimsMatchFormat.mapArenaMissing()));
            return 0;
        }
        source.sendSuccess(() -> RimsFeedback.success(RimsMatchFormat.zoneStarted(seed)), true);
        return 1;
    }

    /** {@code /pubbgame zonestop}: drops the ring timeline. */
    private static int zoneStop(CommandSourceStack source) {
        if (!requireGamemaster(source, "zonestop")) {
            return 0;
        }
        boolean stopped = RimsZoneHost.stop();
        source.sendSuccess(() -> RimsFeedback.detail(RimsMatchFormat.zoneStopped(stopped)), false);
        return stopped ? 1 : 0;
    }

    /** {@code /pubbgame zonestatus}: tier, phase and ring size of the current zone. */
    private static int zoneStatus(CommandSourceStack source) {
        String status = RimsZoneHost.status();
        source.sendSuccess(() -> RimsFeedback.detail(RimsMatchFormat.mapStatus(status)), false);
        return RimsZoneHost.active() ? 1 : 0;
    }

    /**
     * {@code /pubbgame ring1..ring5}: draws one zone tier's ring with particles (vanilla-client visual).
     *
     * @param source the command source
     * @param tier the zone tier, 1..5
     * @return {@code 1} when the ring was drawn
     */
    private static int ring(CommandSourceStack source, int tier) {
        if (!requireGamemaster(source, "ring")) {
            return 0;
        }
        Optional<ServerLevel> arena = RimsArenaService.arena(source.getServer());
        if (arena.isEmpty()) {
            source.sendFailure(RimsFeedback.failure(RimsMatchFormat.mapArenaMissing()));
            return 0;
        }
        int size = PubbZonePlan.targetSizeMilli(tier) / PubbZonePlan.MILLI;
        PubbZonePlan.Ring drawn = new PubbZonePlan.Ring(500, 500, size * PubbZonePlan.MILLI);
        int drawnParticles = PubbZoneVisual.draw(arena.get(), drawn, PubbZoneVisual.Style.CURRENT);
        for (net.minecraft.server.level.ServerPlayer player : arena.get().players()) {
            drawnParticles += PubbZoneVisual.drawCentre(player, drawn);
        }
        int particles = drawnParticles;
        int receivers = arena.get().players().size();
        source.sendSuccess(() -> RimsFeedback.success(
                RimsMatchFormat.ringDrawn(tier, size, receivers, particles)), true);
        return 1;
    }

    /** {@code /pubbgame borderreset}: restores the vanilla border on the arena. */
    private static int borderReset(CommandSourceStack source) {
        if (!requireGamemaster(source, "borderreset")) {
            return 0;
        }
        Optional<ServerLevel> arena = RimsArenaService.arena(source.getServer());
        if (arena.isEmpty()) {
            source.sendFailure(RimsFeedback.failure(RimsMatchFormat.mapArenaMissing()));
            return 0;
        }
        PubbZoneBorder.reset(arena.get());
        source.sendSuccess(() -> RimsFeedback.detail(RimsMatchFormat.borderReset()), true);
        return 1;
    }

    /** Places one container and reports it. */
    private static int placeLoot(io.github.shir0tak1na.rims.services.loot.LootCatalogHost loot,
            CommandSourceStack source, int x, int z, PubbLootRecipes.Tier tier, long seed) {
        Optional<RimsLootChestHost.Placed> placed = RimsLootChestHost.place(source.getServer(), loot, x, z,
                tier, seed);
        if (placed.isEmpty()) {
            source.sendFailure(RimsFeedback.failure(RimsMatchFormat.mapArenaMissing()));
            return 0;
        }
        source.sendSuccess(() -> RimsFeedback.success(RimsMatchFormat.lootPlaced(placed.get().describe())),
                true);
        return 1;
    }

    private static int join(RimsTickHost host, CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(RimsFeedback.failure(RimsMatchFormat.notPlayer()));
            return 0;
        }
        RimsMatchOffice office = host.matchOffice();
        String id = RimsParticipantIds.of(player);
        MatchState state = office.flow().state();
        // An eliminated participant never regains a place in the round: the roster keeps them in the
        // match as a spectator, and a join must not turn that spectator back into a survivor.
        if (office.isEliminated(id)) {
            source.sendFailure(RimsFeedback.failure(
                    RimsMatchFormat.joinEliminated(id, office.roster().aliveCount())));
            return 0;
        }
        // Sign-up is only open before the fight: a mid-round join would add a survivor the round never
        // counted, which no HUD, broadcast or win rule ever saw.
        if (!office.isParticipant(id) && !joinOpen(state)) {
            source.sendFailure(RimsFeedback.failure(RimsMatchFormat.joinClosed(state)));
            return 0;
        }
        // A record an interrupted restore still owns must be finished first: it no longer covers the
        // whole backpack, so isolating the player again would hand the saved stacks out twice later.
        if (RimsArenaService.restorePending(id)) {
            RimsArenaRestore.Outcome retried =
                    RimsArenaService.restoreParticipant(source.getServer(), player);
            if (!retried.restored()) {
                source.sendFailure(RimsFeedback.failure(RimsMatchFormat.joinRestorePending(id, retried)));
                return 0;
            }
        }
        office.join(id);
        source.sendSuccess(() -> RimsFeedback.success(
                RimsMatchFormat.joined(id, office.roster().matchPlayers())), false);
        // A registered participant is dropped into the arena right away; a missing arena only warns.
        RimsArenaService.sendToArena(player);
        return 1;
    }

    /**
     * Whether a new participant may register in this phase, the legacy sign-up window.
     *
     * @param state the state the flow is in
     * @return {@code true} for {@link MatchState#IDLE} and {@link MatchState#AIRDROP}
     */
    private static boolean joinOpen(MatchState state) {
        return state == MatchState.IDLE || state == MatchState.AIRDROP;
    }

    private static int leave(RimsTickHost host, CommandSourceStack source) {
        ServerPlayer player = source.getPlayer();
        if (player == null) {
            source.sendFailure(RimsFeedback.failure(RimsMatchFormat.notPlayer()));
            return 0;
        }
        // The office decides whether this is a pre-round leave or an in-round elimination, so the
        // rule has one home and the handler only renders the answer it gets back.
        String id = RimsParticipantIds.of(player);
        RimsMatchOffice.LeaveResult result = host.matchOffice().leave(id,
                RimsEliminationService.effects(source.getServer()));
        if (result.kind() == RimsMatchOffice.LeaveKind.NOT_IN_ROSTER) {
            source.sendFailure(RimsFeedback.failure(RimsMatchFormat.notInRoster(id, result.players())));
            return 0;
        }
        if (result.kind() == RimsMatchOffice.LeaveKind.ALREADY_ELIMINATED) {
            source.sendFailure(RimsFeedback.failure(RimsMatchFormat.alreadyEliminated(id, result.alive())));
            return 0;
        }
        if (result.eliminated()) {
            source.sendSuccess(() -> RimsFeedback.warning(
                    RimsMatchFormat.leftAsEliminated(id, result.alive())), false);
            return 1;
        }
        // The participant is back in the lobby: hand them the state the arena took away.
        RimsArenaRestore.Outcome restore = RimsArenaService.restoreParticipant(source.getServer(), player);
        if (restore.snapshotMissing()) {
            LOGGER.debug("[RIMS] /pubbgame leave: {} had no pre-arena snapshot; nothing to restore", id);
        } else if (!restore.restored()) {
            LOGGER.warn("[RIMS] /pubbgame leave: pre-arena state of {} was not fully restored ({})",
                    id, restore);
        }
        LOGGER.info("[RIMS] /pubbgame leave: restored={}/1 participant={} outcome={}",
                restore.restored() ? 1 : 0, id, restore);
        source.sendSuccess(() -> RimsFeedback.success(RimsMatchFormat.left(id, result.players())), false);
        return 1;
    }

    private static int start(RimsTickHost host, CommandSourceStack source) {
        if (!requireGamemaster(source, "start")) {
            return 0;
        }
        RimsMatchOffice matchOffice = host.matchOffice();
        MatchState before = matchOffice.flow().state();
        // Legacy order: admit (CLEARING) -> build the map (BUILDING) -> airdrop (AIRDROP). The build
        // runs on the tick budget; this command only starts it and returns.
        Optional<String> rejected = matchOffice.admit();
        if (rejected.isPresent()) {
            source.sendFailure(RimsFeedback.failure(RimsMatchFormat.startRejected(rejected.get())));
            return 0;
        }
        Optional<String> buildRejected = matchOffice.beginBuild();
        if (buildRejected.isPresent()) {
            matchOffice.abort("beginBuild rejected");
            source.sendFailure(RimsFeedback.failure(RimsMatchFormat.startRejected(buildRejected.get())));
            return 0;
        }
        long seed = System.nanoTime() % 1_000_000L;
        if (RimsMapBuildHost.start(source.getServer(), seed).isEmpty()) {
            // No arena: drop the preparation so the round does not sit in BUILDING forever.
            matchOffice.abort("arena missing");
            source.sendFailure(RimsFeedback.failure(RimsMatchFormat.mapArenaMissing()));
            return 0;
        }
        MatchState after = matchOffice.flow().state();
        source.sendSuccess(() -> RimsFeedback.success(
                RimsMatchFormat.transitioned("对局准备", before, after)), true);
        source.sendSuccess(() -> RimsFeedback.detail(RimsMatchFormat.mapStarted(seed)), false);
        return 1;
    }

    private static int go(RimsTickHost host, CommandSourceStack source) {
        if (!requireGamemaster(source, "go")) {
            return 0;
        }
        RimsMatchOffice office = host.matchOffice();
        MatchState before = office.flow().state();
        MinecraftServer server = source.getServer();
        // READY_CHECK before COMMIT: a participant who cannot be moved into the arena keeps the round
        // out of RUNNING instead of leaving it half initialised (review A-05).
        RimsMatchReadiness.Outcome readiness =
                RimsMatchReadiness.prepare(office.roster().aliveIds(), id -> prepareArena(server, id));
        if (!readiness.committed()) {
            rollbackPrepared(server, readiness.prepared());
            LOGGER.warn("[RIMS] /pubbgame go: ready check aborted ({}); the flow stays {}",
                    readiness.describe(), RimsFlowFormat.stateLabel(before));
            source.sendFailure(RimsFeedback.failure(
                    RimsMatchFormat.readyCheckFailed(readiness.failList())));
            return 0;
        }
        Optional<String> rejected = office.beginRunning();
        if (rejected.isPresent()) {
            rollbackPrepared(server, readiness.prepared());
            source.sendFailure(RimsFeedback.failure(RimsMatchFormat.runningRejected(rejected.get())));
            return 0;
        }
        MatchState after = office.flow().state();
        LOGGER.info("[RIMS] /pubbgame go: ready check passed ({}); state {} -> {}",
                readiness.describe(), RimsFlowFormat.stateLabel(before),
                RimsFlowFormat.stateLabel(after));
        source.sendSuccess(() -> RimsFeedback.success(
                RimsMatchFormat.transitioned("进入对局", before, after)), true);
        return 1;
    }

    /**
     * READY_CHECK step for one participant: online, and the arena accepted them.
     *
     * @param server the running server, {@code null} only while it is shutting down
     * @param id participant id
     * @return {@code true} when the participant is prepared for the round
     */
    private static boolean prepareArena(MinecraftServer server, String id) {
        if (server == null) {
            return false;
        }
        ServerPlayer player = server.getPlayerList().getPlayerByName(id);
        if (player == null) {
            LOGGER.warn("[RIMS] /pubbgame go: alive participant {} is not online; the round does not"
                    + " start", id);
            return false;
        }
        return RimsArenaService.sendToArena(player);
    }

    /**
     * Puts back the participants a refused ready check already moved.
     *
     * <p>Without this an aborted {@code go} would leave half the roster isolated inside the arena
     * while the flow still says {@code AIRDROP}: exactly the half-initialised round A-05 describes.</p>
     *
     * @param server the running server, {@code null} only while it is shutting down
     * @param prepared the ids this call already prepared
     */
    private static void rollbackPrepared(MinecraftServer server, List<String> prepared) {
        if (server == null || prepared.isEmpty()) {
            return;
        }
        for (String id : prepared) {
            ServerPlayer player = server.getPlayerList().getPlayerByName(id);
            if (player == null) {
                continue;
            }
            RimsArenaRestore.Outcome outcome = RimsArenaService.restoreParticipant(server, player);
            LOGGER.info("[RIMS] /pubbgame go: rolled {} back after an aborted ready check ({})",
                    id, outcome);
        }
    }

    private static int stop(RimsTickHost host, CommandSourceStack source) {
        if (!requireGamemaster(source, "stop")) {
            return 0;
        }
        RimsMatchOffice office = host.matchOffice();
        // Read the participants before the roster is cleared: every one of them - survivors and the
        // spectators parked by an elimination alike - goes back to their pre-arena state.
        List<String> participants = office.roster().ids();
        int cleared = participants.size();
        RimsArenaRestore.Summary summary =
                RimsArenaService.restoreParticipants(source.getServer(), participants);
        office.stop();
        source.sendSuccess(() -> RimsFeedback.success(RimsMatchFormat.stopped(cleared)), true);
        LOGGER.info("[RIMS] /pubbgame stop: {} of {} participant(s) restored to their pre-arena state"
                + " ({})", summary.restored(), cleared, summary.describe());
        // "skipped" is every participant this call did not fully restore, and that includes the ones a
        // respawn or reconnect retry already handed back - the record is gone by then. Only the ids the
        // store still holds are actually outstanding, and naming the others as "still in the store" was
        // the misleading half of a live run: a participant restored on respawn was reported as stuck.
        List<String> stillHeld = summary.skipped().stream()
                .filter(RimsArenaService::hasSnapshot)
                .toList();
        if (!stillHeld.isEmpty()) {
            LOGGER.warn("[RIMS] /pubbgame stop: the pre-arena state of {} participant(s) is still held:"
                    + " {} (a retry runs on respawn and on reconnect, or the next /pubbgame stop)",
                    stillHeld.size(), String.join(",", stillHeld));
        } else if (!summary.complete()) {
            LOGGER.info("[RIMS] /pubbgame stop: every participant the store still knew about is back;"
                    + " the skipped ones had already been restored by an earlier retry ({})",
                    summary.skipList());
        }
        // The office stays pure Java: the world-side clean-up runs here, outside it.
        ResetReport reset = RimsArenaService.resetArena(source.getServer());
        source.sendSuccess(() -> RimsFeedback.detail(RimsMatchFormat.arenaResetLine(reset)), false);
        return 1;
    }

    /**
     * {@code /pubbgame build}: places whatever mapgen v0 still has to place.
     *
     * <p>Resolves {@code rims:arena} first and refuses with a chat line when the dimension is not
     * loaded, because the service needs a level. The service never throws: a missing template or a
     * refused placement becomes one failed slot, the remaining slots are still attempted, and this
     * handler prints the {@code state=} counters plus one line per failed slot. After a
     * {@link MapgenState#DEGRADED} pass a plain build retries only the failed slots, so restoring a
     * template and building again picks it up without re-placing the slots that already landed.</p>
     *
     * @param source the command source that asked for the build
     * @return {@code 1} when the map is complete afterwards, {@code 0} otherwise
     */
    private static int build(CommandSourceStack source) {
        return build(source, false);
    }

    /**
     * {@code /pubbgame rebuild}: places all four colour templates again.
     *
     * <p>The forced counterpart of {@code build}: it skips no slot, so it <strong>overwrites the
     * structures that are already in the arena</strong>. Same permission, same feedback shape.</p>
     *
     * @param source the command source that asked for the rebuild
     * @return {@code 1} when the map is complete afterwards, {@code 0} otherwise
     */
    private static int rebuild(CommandSourceStack source) {
        return build(source, true);
    }

    private static int build(CommandSourceStack source, boolean rebuild) {
        if (!requireGamemaster(source, rebuild ? "rebuild" : "build")) {
            return 0;
        }
        Optional<ServerLevel> arena = RimsArenaService.arena(source.getServer());
        if (arena.isEmpty()) {
            source.sendFailure(RimsFeedback.failure(RimsMapgenFormat.arenaMissing()));
            return 0;
        }
        BuildReport report = rebuild
                ? RimsMapgenService.rebuild(arena.get())
                : RimsMapgenService.build(arena.get());
        source.sendSuccess(() -> report.built()
                ? RimsFeedback.success(RimsMapgenFormat.builtLine(report))
                : RimsFeedback.warning(RimsMapgenFormat.builtLine(report)), true);
        for (String line : RimsMapgenFormat.failureLines(report)) {
            source.sendFailure(RimsFeedback.failure(line));
        }
        if (report.rebuildRequired()) {
            // A slot failed while writing: the arena may hold part of the template and a plain build
            // will refuse to retry it, so name the recovery command here (A-04).
            source.sendFailure(RimsFeedback.failure(RimsMapgenFormat.rebuildRequiredLine(report)));
        }
        return report.built() ? 1 : 0;
    }

    /**
     * {@code /pubbgame map [seed]}: starts the D3 map build on the current arena.
     *
     * <p>One build at a time: starting again replaces the previous one, which is the operator's way to
     * abandon a bad plan. The build itself is tick-budgeted, so the command returns immediately.</p>
     *
     * <p>No seed argument on purpose: Fabric 26.x rejects both Brigadier {@code longArg()} and
     * {@code word()} at command registration time ("Invalid argument type"), and that exception takes
     * the whole server boot down. The generated seed is echoed in chat and in the log so a build can
     * still be identified; a seeded form needs a vanilla argument type and is a later change.</p>
     *
     * @param source the command source that asked for the build
     * @param seed the plan seed, or a generated one
     * @return {@code 1} when a build started, {@code 0} otherwise
     */
    private static int map(CommandSourceStack source, long seed) {
        if (!requireGamemaster(source, "map")) {
            return 0;
        }
        if (RimsMapBuildHost.start(source.getServer(), seed).isEmpty()) {
            source.sendFailure(RimsFeedback.failure(RimsMatchFormat.mapArenaMissing()));
            return 0;
        }
        source.sendSuccess(() -> RimsFeedback.success(RimsMatchFormat.mapStarted(seed)), true);
        return 1;
    }

    /** {@code /pubbgame mapstatus}: the counters of the current build, or none. */
    private static int mapStatus(CommandSourceStack source) {
        String status = RimsMapBuildHost.status();
        source.sendSuccess(() -> RimsFeedback.detail(RimsMatchFormat.mapStatus(status)), false);
        return RimsMapBuildHost.active() ? 1 : 0;
    }

    /** {@code /pubbgame mapcancel}: drops the current build without waiting for it to fail. */
    private static int mapCancel(RimsTickHost host, CommandSourceStack source) {
        if (!requireGamemaster(source, "mapcancel")) {
            return 0;
        }
        boolean cancelled = RimsMapBuildHost.cancel();
        // A cancelled build must not leave the round stuck in BUILDING.
        if (host.matchOffice().abort("map build cancelled")) {
            source.sendSuccess(() -> RimsFeedback.detail(
                    RimsMatchFormat.transitioned("建图取消", MatchState.BUILDING, host.matchOffice().flow().state())),
                    false);
        }
        source.sendSuccess(() -> RimsFeedback.detail(RimsMatchFormat.mapCancelled(cancelled)), false);
        return cancelled ? 1 : 0;
    }

    private static int eliminate(RimsTickHost host, CommandSourceStack source, ServerPlayer target) {
        if (!requireGamemaster(source, "eliminate")) {
            return 0;
        }
        // The same entry as a death: roster, spectator switch, spectator spawn, broadcast, lastEliminated.
        String id = RimsParticipantIds.of(target);
        EliminationOutcome outcome = RimsEliminationService.eliminate(host.matchOffice(), id,
                source.getServer());
        if (!outcome.eliminated()) {
            source.sendFailure(RimsFeedback.failure(RimsMatchFormat.eliminateRejected(id)));
            return 0;
        }
        if (outcome.kind() == EliminationOutcome.Kind.ELIMINATED_OFFLINE) {
            // The selector only names online players, so this is a guard, not a reachable path today.
            source.sendSuccess(() -> RimsFeedback.warning(
                    RimsMatchFormat.eliminatedOffline(id, outcome.alive())), true);
            return 1;
        }
        source.sendSuccess(() -> RimsFeedback.success(
                RimsMatchFormat.eliminated(id, outcome.alive())), true);
        return 1;
    }

    private static int status(RimsTickHost host, CommandSourceStack source) {
        RimsMatchOffice office = host.matchOffice();
        MatchRosterView roster = office.roster();
        source.sendSuccess(() -> RimsFeedback.success(RimsMatchFormat.statusLine(office.flow().state(),
                office.flow().timer(), roster.matchPlayers(), roster.aliveCount(),
                office.eliminatedCount(), office.lastEliminated(), office.lastOutcome())), false);
        MinecraftServer server = source.getServer();
        source.sendSuccess(() -> RimsFeedback.detail(RimsMatchFormat.arenaStatusLine(
                RimsArenaService.loaded(server), RimsArenaService.arenaPlayers(server, roster))), false);
        source.sendSuccess(() -> RimsFeedback.detail(RimsMatchFormat.arenaResetLine(
                RimsArenaService.lastReset().orElse(null))), false);
        source.sendSuccess(() -> RimsFeedback.detail(RimsMapgenFormat.statusLine(
                RimsMapgenService.lastBuild().orElse(null))), false);
        return 1;
    }

    private static boolean requireGamemaster(CommandSourceStack source, String action) {
        // Check in the handler: MC 26.4/Fabric command metadata accepts only vanilla permission checks here.
        if (source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
            return true;
        }
        source.sendFailure(RimsFeedback.failure(RimsMatchFormat.permissionDenied(action)));
        return false;
    }
}
