package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.api.match.MatchRosterView;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Prediction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * The single arena dimension: resolve {@code rims:arena}, move a player into it, and keep it clean.
 *
 * <h2>Hygiene</h2>
 * <p>Two world-side operations belong to this class because they need a {@code ServerLevel}:
 * {@link #ensurePlatform(MinecraftServer)} lays the {@code 15x15} smooth-stone spawn platform once per
 * server start, and {@link #resetArena(MinecraftServer)} discards every non-player entity and restores
 * that same platform layer between rounds. Both are idempotent and only ever touch the one platform
 * layer below the spawn; the geometry itself lives in the pure {@link RimsArenaPlatform}.</p>
 *
 * <h2>Architecture position</h2>
 * <p>RFM-010's near-term architecture B keeps one dedicated, pre-created dimension per active
 * instance. This slice implements its capacity-1 corner only - one arena dimension, reused by one
 * round at a time - so no dimension pool, lease or reset protocol is introduced here. The dimension
 * itself is data: {@code data/rims/dimension/arena.json} declares the flat preset (bedrock plus 128
 * water layers, meadow biome, no features and no lakes) and {@code data/rims/dimension_type/
 * arena.json} the frozen datapack's dimension type, both cargo-culted from {@code pubb:arena} with
 * the namespace swapped.
 *
 * <h2>Missing dimension</h2>
 * <p>{@link MinecraftServer#getLevel(ResourceKey)} answers {@code null} for a level that was never
 * created - a removed or broken data pack, or a dimension type that failed to load. Teleporting to a
 * {@code null} level would throw inside the server, so {@link #arena(MinecraftServer)} reports the
 * absence, logs it, and every caller then refuses to move the player at all. A command still
 * succeeds and the round still runs; only the teleport is skipped, and {@code /pubbgame status}
 * shows {@code arena=missing} instead of failing the operator's round.
 *
 * <h2>Round trip</h2>
 * <p>Entering and leaving the arena is not a one-way door. {@link #sendToArena(ServerPlayer)} records the
 * pre-arena state first - dimension, coordinates, rotation, game mode and the whole inventory image -
 * and only then teleports and empties the backpack; {@link #restoreParticipant} and
 * {@link #restoreParticipants} hand that state back, position first, then the purge of the match
 * backpack, then the items, then the game mode - so the round's loot stays in the round (D-01) and
 * any stack that still does not fit is dropped at the origin instead of in an arena that
 * {@link #resetArena(MinecraftServer)} is about to sweep. Each successful step is marked on the
 * record, so an interrupted restore resumes instead of handing stacks out twice. The records are the
 * memory-only {@link RimsArenaSnapshotStore}: a crash loses them, which is documented in
 * {@code KNOWN_LIMITS.md}; {@link #restoreAllOnShutdown(MinecraftServer)} is the mitigation that
 * hands back everything still held while the server can still do it. The order itself, including what
 * a refused teleport must leave behind, is {@link RimsArenaEntry}; the teleport verdict and its log
 * line are {@link RimsArenaTeleport}.</p>
 *
 * <h2>Threading</h2>
 * <p>Every method runs on the server thread: they are called from the {@code /pubbgame} handlers, from
 * the death listener and from {@code SERVER_STARTED}, all of which the server invokes on its own
 * thread.</p>
 */
final class RimsArenaService {
    private static final Logger LOGGER = LoggerFactory.getLogger(RimsCore.MOD_ID);

    /** {@code rims:arena}, the one dimension this slice owns; a pool would add keys, not change this one. */
    static final ResourceKey<Level> ARENA_KEY = ResourceKey.create(Registries.DIMENSION,
            Identifier.fromNamespaceAndPath(RimsArenaPlacement.ARENA_NAMESPACE,
                    RimsArenaPlacement.ARENA_PATH));

    /** Silent block flags: clients receive the new state, no neighbour or shape cascade is fired. */
    private static final int PLATFORM_FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    /** Result of the most recent {@link #resetArena(MinecraftServer)}; {@code null} before the first. */
    private static ResetReport lastReset;

    /**
     * Pre-arena state of every participant, keyed by participant id.
     *
     * <p>Filled by {@link #sendToArena(ServerPlayer)} before the teleport and consumed by
     * {@link #restoreParticipant} / {@link #restoreParticipants}. It is one memory map for the whole
     * server run and deliberately not persisted: see {@code KNOWN_LIMITS.md}.</p>
     */
    private static final RimsArenaSnapshotStore<ItemStack[]> SNAPSHOTS = new RimsArenaSnapshotStore<>();

    /**
     * The durable home of {@link #SNAPSHOTS}, bound to one server run.
     *
     * <p>{@code null} before {@code SERVER_STARTED} and after {@code SERVER_STOPPING}: the archive is
     * per world, so a reloaded server in the same JVM reads its own file instead of inheriting the
     * previous instance's records (the A-03 half of the same problem).</p>
     */
    private static RimsArenaSnapshotArchive archive;

    private RimsArenaService() {
    }

    /**
     * Resolves the arena level, logging and returning empty when the server has no such dimension.
     *
     * @param server the running server, may be {@code null} for a player that is already leaving
     * @return the arena level, or empty when it is not loaded
     */
    static Optional<ServerLevel> arena(MinecraftServer server) {
        if (server == null) {
            LOGGER.warn("[RIMS] arena dimension {} is unavailable: the player has no server yet",
                    RimsArenaPlacement.ARENA_DIMENSION_ID);
            return Optional.empty();
        }
        ServerLevel level = server.getLevel(ARENA_KEY);
        if (level == null) {
            LOGGER.warn("[RIMS] arena dimension {} is not loaded; refusing to teleport."
                    + " Check data/rims/dimension/arena.json, data/rims/dimension_type/arena.json"
                    + " and data/rims/world_clock/arena.json in the Mod JAR",
                    RimsArenaPlacement.ARENA_DIMENSION_ID);
            return Optional.empty();
        }
        return Optional.of(level);
    }

    /**
     * Whether the arena level exists right now, without logging: the {@code arena=loaded|missing} half
     * of {@code /pubbgame status}.
     *
     * @param server the running server, may be {@code null}
     * @return {@code true} when {@link #ARENA_KEY} resolves to a loaded level
     */
    static boolean loaded(MinecraftServer server) {
        return server != null && server.getLevel(ARENA_KEY) != null;
    }

    /**
     * Sends one participant to the arena spawn {@code 0, 100, 0}, faces them at yaw 0 / pitch 0 and
     * starts the round in an empty backpack.
     *
     * <h2>Order</h2>
     * <ol>
     *   <li>record the origin - dimension, coordinates, rotation, game mode and the whole inventory
     *       image - before anything is moved, because the pre-teleport state is the only thing a later
     *       restore can return to;</li>
     *   <li>teleport to the arena spawn and keep the verdict of the server;</li>
     *   <li>switch the participant to {@code SURVIVAL}, clear what the lobby left behind and empty the
     *       backpack, but only when the teleport happened: a refused teleport leaves the player in the
     *       world they were in and must not take their gear away.</li>
     * </ol>
     *
     * <p>A refused teleport keeps the snapshot: the player is still where the record says they are, so
     * the record is still true and the next join or {@code /pubbgame stop} can use it. The record
     * carries whether its backpack was actually taken, so the restore never hands the same items back
     * twice.</p>
     *
     * <p>A repeated join of the same participant, or a {@code /pubbgame go} that moves somebody who is
     * already inside the arena, keeps the first snapshot and never empties the inventory again, so the
     * lobby state cannot be overwritten by an arena state. A player who is already standing in the
     * arena without a snapshot - an operator teleport, for instance - is recorded as well, with a
     * warning, because a record that only restores their position is still better than none.</p>
     *
     * @param player the player to move
     * @return {@code true} when the server moved the player into the arena
     */
    static boolean sendToArena(ServerPlayer player) {
        resolveRekey(player);
        String id = RimsParticipantIds.of(player);
        RimsArenaEntry.Result result = RimsArenaEntry.enter(new LiveEntry(player));
        if (!result.moved()) {
            if (result.pendingRestore()) {
                LOGGER.warn("[RIMS] arena entry refused for {}: an interrupted pre-arena restore still"
                        + " owns the saved state; finish it (a retry runs on respawn and on reconnect)"
                        + " before the participant can enter again", id);
                return false;
            }
            // Warn with the state that matters: the record survives and the backpack was untouched.
            LOGGER.warn("[RIMS] arena entry aborted for {}: the teleport did not happen;"
                    + " pre-arena snapshot held={}, backpack untouched={}", id, result.snapshotHeld(),
                    !result.cleared());
            return false;
        }
        LOGGER.info("[RIMS] arena entry done for {}: {}", id, result.describe());
        return true;
    }

    /**
     * Parks one eliminated participant at the arena spectator spawn {@code 0, 140, 0} and switches
     * them to {@link GameType#SPECTATOR}.
     *
     * <p>The game mode is applied even when the teleport is skipped, so a missing arena never leaves
     * an eliminated participant able to keep fighting in the world they died in.</p>
     *
     * @param player the eliminated player
     * @return {@code true} when the server moved the player into the arena
     */
    static boolean sendToSpectatorSpawn(ServerPlayer player) {
        return teleport(player, RimsArenaPlacement.SPECTATOR_SPAWN, true).moved();
    }

    /**
     * Whether one player is standing in {@code rims:arena} right now.
     *
     * <p>Two callers ask this: the interference gate of the PUBB weapons, which only fires between two
     * alive participants inside the arena, and the target half of the same gate. The comparison uses
     * the dimension id instead of the level object, so it stays correct across a dimension reload.</p>
     *
     * @param player the player to test, never {@code null}
     * @return {@code true} when the player's current dimension is {@link RimsArenaPlacement#ARENA_DIMENSION_ID}
     */
    static boolean inArena(ServerPlayer player) {
        return RimsArenaPlacement.ARENA_DIMENSION_ID.equals(dimensionId(player));
    }

    /**
     * {@code /pubbgame leave} before the round: hands one participant their pre-arena state back.
     *
     * <p>The office decides whether a leave is a plain leave or an elimination; only the plain one
     * restores here. An eliminated participant keeps the snapshot and stays a spectator until
     * {@code /pubbgame stop} restores everybody.</p>
     *
     * @param server the running server, {@code null} only while it is shutting down
     * @param player the participant who left the sign-up
     * @return what the restore did
     */
    static RimsArenaRestore.Outcome restoreParticipant(MinecraftServer server, ServerPlayer player) {
        return RimsArenaRestore.restore(SNAPSHOTS, RimsParticipantIds.of(player),
                new ArenaRestoreEffects(server));
    }

    /**
     * {@code /pubbgame stop}: hands every listed participant their pre-arena state back.
     *
     * <p>The ids are passed in because the office clears the roster on stop; the caller reads them
     * first. Every roster member is restored, survivors and eliminated spectators alike, which is what
     * makes the elimination park temporary instead of permanent.</p>
     *
     * @param server the running server, {@code null} only while it is shutting down
     * @param ids participant ids to restore, in roster order
     * @return how many participants were fully restored, and which ones were not
     */
    static RimsArenaRestore.Summary restoreParticipants(MinecraftServer server, List<String> ids) {
        return RimsArenaRestore.restoreAll(SNAPSHOTS, ids, new ArenaRestoreEffects(server));
    }

    /**
     * Loads the world's snapshot archive and starts persisting every change; called from
     * {@code SERVER_STARTED}, once the world folder and the registries exist.
     *
     * <p>The listener is installed after the load, so reading the file cannot immediately write an
     * empty one back over records that are still being loaded.</p>
     *
     * @param server the server that just started, never {@code null}
     * @return what the archive held, so the composition root can log one line
     * @throws NullPointerException when {@code server} is {@code null}
     */
    static RimsArenaSnapshotArchive.LoadResult openArchive(MinecraftServer server) {
        archive = RimsArenaSnapshotArchive.forItems(server, SNAPSHOTS);
        RimsArenaSnapshotArchive.LoadResult loaded = archive.load();
        RimsArenaSnapshotStore<ItemStack[]> persisted = SNAPSHOTS;
        persisted.onChanged(() -> {
            RimsArenaSnapshotArchive target = archive;
            if (target != null) {
                target.save();
            }
        });
        return loaded;
    }

    /** The archive file of this server run, or {@code null} before the first archive was opened. */
    static java.nio.file.Path archivePath() {
        return archive == null ? null : archive.file();
    }

    /** Drops the archive binding; the next {@code SERVER_STARTED} opens a fresh one. */
    static void closeArchive() {
        archive = null;
    }

    /**
     * Every participant this server run still holds a pre-arena snapshot for, in capture order.
     *
     * @return the participant ids, a copy
     */
    static List<String> pendingSnapshotIds() {
        return SNAPSHOTS.ids();
    }

    /**
     * Whether a restore of this participant was interrupted after at least one step.
     *
     * <p>The {@code /pubbgame join} gate asks this: a participant whose position or items are already
     * partly back must not be isolated again, because the record no longer covers the whole backpack
     * and the retry would hand the same stacks out twice.</p>
     *
     * @param id participant id
     * @return {@code true} when the held record is in
     *         {@link RimsArenaSnapshotStore.Phase#RESTORING}
     */
    static boolean restorePending(String id) {
        return SNAPSHOTS.restorePending(id);
    }

    /**
     * Whether this server run holds a pre-arena snapshot for this player, by name or by UUID.
     *
     * <p>A record captured before a rename is filed under the old name, so the name alone is not a
     * reliable answer; the UUID is (A-06).</p>
     *
     * @param player the player to test, never {@code null}
     * @return {@code true} when a record is held under the current name or under their UUID
     */
    static boolean hasSnapshot(ServerPlayer player) {
        return hasSnapshot(RimsParticipantIds.of(player))
                || SNAPSHOTS.idForUuid(player.getUUID().toString()).isPresent();
    }

    /**
     * Whether this server run still holds a pre-arena snapshot for the participant.
     *
     * @param id participant id
     * @return {@code true} when a record is held, whether it is intact or half restored
     */
    static boolean hasSnapshot(String id) {
        return SNAPSHOTS.contains(id);
    }

    /**
     * The phase of the held record, for {@code /pubbgame status} and the retry log lines.
     *
     * @param id participant id
     * @return the phase, empty when the participant has no snapshot
     */
    static Optional<RimsArenaSnapshotStore.Phase> snapshotPhase(String id) {
        return SNAPSHOTS.phase(id);
    }

    /**
     * Hands every held snapshot back while the server can still do it, from {@code SERVER_STOPPING}.
     *
     * <p>This is a mitigation, not persistence: it covers an ordinary {@code stop} for the players who
     * are online at that moment, and it cannot cover an offline participant or a killed process. The
     * event is not a guarantee either - a shutdown that never reaches this hook restores nothing - so
     * the memory-only store stays a documented limitation. The call never throws: a broken shutdown is
     * worse than a lost restore, and every snapshot that could not be handed back is logged.</p>
     *
     * @param server the server that is stopping, {@code null} while none is attached
     * @return how many participants were restored, and which ones were not
     */
    static RimsArenaRestore.Summary restoreAllOnShutdown(MinecraftServer server) {
        List<String> ids = pendingSnapshotIds();
        if (ids.isEmpty()) {
            return new RimsArenaRestore.Summary(0, 0, List.of());
        }
        try {
            RimsArenaRestore.Summary summary =
                    RimsArenaRestore.restoreAll(SNAPSHOTS, ids, new ArenaRestoreEffects(server));
            if (summary.complete()) {
                LOGGER.info("[RIMS] shutdown restore handed back every pre-arena snapshot held at stop"
                        + ": {}", summary.describe());
            } else {
                LOGGER.warn("[RIMS] shutdown restore could not hand back every pre-arena snapshot: {};"
                        + " the remaining records die with this process", summary.describe());
            }
            return summary;
        } catch (RuntimeException failed) {
            LOGGER.warn("[RIMS] shutdown restore aborted: {}; {} pre-arena snapshot(s) stay unrestored",
                    failed.toString(), SNAPSHOTS.size());
            return new RimsArenaRestore.Summary(0, ids.size(), ids);
        }
    }

    /**
     * Retries a restore that a death, a death screen or a reconnect left behind.
     *
     * <p>The caller decides whether a retry is safe - the round owns the player while it is running -
     * and this method only answers what happened to the held record. A participant without a snapshot
     * is reported as {@link RimsArenaRestore.Outcome#NO_SNAPSHOT} and never touched.</p>
     *
     * @param server the running server, {@code null} while none is attached
     * @param player the participant that just respawned or reconnected
     * @return what the retry did
     */
    static RimsArenaRestore.Outcome restoreIfPending(MinecraftServer server, ServerPlayer player) {
        resolveRekey(player);
        String id = RimsParticipantIds.of(player);
        if (!hasSnapshot(id)) {
            return RimsArenaRestore.Outcome.NO_SNAPSHOT;
        }
        RimsArenaRestore.Outcome outcome = restoreParticipant(server, player);
        if (outcome.restored()) {
            LOGGER.info("[RIMS] pre-arena state of {} restored by the retry after respawn or reconnect",
                    id);
        } else {
            LOGGER.warn("[RIMS] pre-arena state of {} is still held after the retry: {} ({})",
                    id, outcome, SNAPSHOTS.phase(id).orElse(null));
        }
        return outcome;
    }

    /**
     * Live {@code arenaPlayers} count for {@code /pubbgame status}: roster members whose player is
     * online in {@code rims:arena}.
     *
     * <p>The mapping player -&gt; dimension id is built here and handed to the pure
     * {@link RimsArenaPlacement#arenaPlayers(MatchRosterView, java.util.function.Function)}, so the
     * counting rule itself needs no server.</p>
     *
     * @param server the running server, may be {@code null}
     * @param roster the round roster's read-only view
     * @return how many registered participants are currently in the arena
     */
    static int arenaPlayers(MinecraftServer server, MatchRosterView roster) {
        if (server == null || roster.matchPlayers() == 0) {
            return 0;
        }
        Map<String, String> dimensionOf = new HashMap<>();
        for (ServerPlayer online : server.getPlayerList().getPlayers()) {
            dimensionOf.put(RimsParticipantIds.of(online), dimensionId(online));
        }
        return RimsArenaPlacement.arenaPlayers(roster, dimensionOf::get);
    }

    /**
     * Lays the {@code 15x15} spawn platform in the arena, one layer below the spawn feet, and reports
     * how many cells it had to write.
     *
     * <p>Called from {@code SERVER_STARTED}, after the datapack and the registries are loaded, so a
     * freshly started server always has a floor under {@code 0, 100, 0}. The method is idempotent: a
     * cell that already holds {@code minecraft:smooth_stone} is skipped without a block update, so a
     * second call writes nothing and a reloaded server does not churn the world.</p>
     *
     * <p>Only the one layer is laid. The column beneath the platform is left alone - the frozen
     * {@code rims:arena} preset keeps its own blocks there, and filling the water below belongs to the
     * map-generation slice, not to this one.</p>
     *
     * @param server the running server, may be {@code null} while no server is attached
     * @return how many platform cells were actually changed, {@code 0} when the platform was already there
     */
    static int ensurePlatform(MinecraftServer server) {
        Optional<ServerLevel> target = arena(server);
        if (target.isEmpty()) {
            LOGGER.warn("[RIMS] arena platform skipped: {} is not loaded; the spawn has no floor yet",
                    RimsArenaPlacement.ARENA_DIMENSION_ID);
            return 0;
        }
        int written = layPlatform(target.get());
        if (written == 0) {
            LOGGER.info("[RIMS] arena platform already present: {} cells at y={} centered on ({}, {})",
                    RimsArenaPlatform.cells().size(), RimsArenaPlatform.Y, RimsArenaPlatform.CENTER_X,
                    RimsArenaPlatform.CENTER_Z);
        } else {
            LOGGER.info("[RIMS] arena platform laid: {} of {} cells at y={} centered on ({}, {})",
                    written, RimsArenaPlatform.cells().size(), RimsArenaPlatform.Y,
                    RimsArenaPlatform.CENTER_X, RimsArenaPlatform.CENTER_Z);
        }
        return written;
    }

    /**
     * Cleans the arena between rounds: every non-player entity is discarded and the platform layer is
     * restored to {@code minecraft:smooth_stone}.
     *
     * <p>The player entities themselves are never removed - a participant standing in the arena is how
     * the next round starts. Everything else is: dropped items, arrows, primed TNT, armour stands, item
     * frames and display entities, all of them through {@link Entity#discard()}. The entity list is
     * copied before discarding, so removing an entity never invalidates the iteration.</p>
     *
     * <p>Block rollback is deliberately flat: only the platform layer is rewritten, so a block a player
     * placed one layer above the platform survives. A cell that already holds smooth stone is skipped,
     * which makes a repeated reset a no-op and keeps the reset free of block-update storms (flags
     * {@code UPDATE_CLIENTS | UPDATE_KNOWN_SHAPE}).</p>
     *
     * @param server the running server, may be {@code null} while no server is attached
     * @return the counts and tick of this clean-up, never {@code null}; all zero when the arena was
     *         already clean or when it is not loaded
     */
    static ResetReport resetArena(MinecraftServer server) {
        long tick = server == null ? 0L : server.getTickCount();
        Optional<ServerLevel> target = arena(server);
        if (target.isEmpty()) {
            lastReset = new ResetReport(0, 0, tick);
            LOGGER.warn("[RIMS] arena reset skipped at tick {}: {} is not loaded; nothing removed or restored",
                    tick, RimsArenaPlacement.ARENA_DIMENSION_ID);
            return lastReset;
        }
        ServerLevel level = target.get();
        List<Entity> doomed = new ArrayList<>();
        for (Entity entity : level.getAllEntities()) {
            if (!(entity instanceof ServerPlayer)) {
                doomed.add(entity);
            }
        }
        for (Entity entity : doomed) {
            entity.discard();
        }
        int restored = layPlatform(level);
        ResetReport report = new ResetReport(doomed.size(), restored, tick);
        lastReset = report;
        LOGGER.info("[RIMS] arena reset at tick {}: entitiesRemoved={} blocksRestored={}{}",
                tick, report.entitiesRemoved(), report.blocksRestored(),
                report.nothingChanged() ? " (arena already clean)" : "");
        return report;
    }

    /** The most recent clean-up of this server run, empty until the first {@link #resetArena}. */
    static Optional<ResetReport> lastReset() {
        return Optional.ofNullable(lastReset);
    }

    /** Forgets the previous server run's clean-up; called from {@code SERVER_STARTED}. */
    static void forgetLastReset() {
        lastReset = null;
    }

    /**
     * Writes {@code minecraft:smooth_stone} into every platform cell that does not hold it yet.
     *
     * @param level the loaded arena level
     * @return how many cells were changed; {@code 0} when the platform was already complete
     */
    private static int layPlatform(ServerLevel level) {
        BlockState smoothStone = Blocks.SMOOTH_STONE.defaultBlockState();
        int written = 0;
        for (RimsArenaPlatform.Cell cell : RimsArenaPlatform.cells()) {
            BlockPos pos = new BlockPos(cell.x(), cell.y(), cell.z());
            if (level.getBlockState(pos).getBlock() == Blocks.SMOOTH_STONE) {
                continue;
            }
            if (level.setBlock(pos, smoothStone, PLATFORM_FLAGS)) {
                written++;
            }
        }
        return written;
    }

    /**
     * Moves one player to an arena spawn and reports the server's verdict with the coordinates that
     * were measured <em>after</em> the attempt.
     *
     * <p>{@code teleportTo} returns whether the server accepted the move; that answer is the only
     * success signal used here. The {@code done} line then reads the player's own level and position
     * instead of repeating the spawn, because a real run showed a level change that had not been
     * followed by the coordinates yet - a log that repeats the target cannot show that, and one that
     * reads the player can say it out loud.</p>
     *
     * @param player the player to move
     * @param spawn the arena target, absolute coordinates plus rotation
     * @param spectator whether to switch the player to spectator afterwards
     * @return what the teleport did, never {@code null}
     */
    private static RimsArenaTeleport.Outcome teleport(ServerPlayer player,
            RimsArenaPlacement.Spawn spawn, boolean spectator) {
        String id = RimsParticipantIds.of(player);
        RimsArenaTeleport.Place requested = new RimsArenaTeleport.Place(
                RimsArenaPlacement.ARENA_DIMENSION_ID, spawn.x(), spawn.y(), spawn.z());
        LOGGER.info("[RIMS] arena teleport requested: player={} from={} at {} -> {} at {}",
                id, dimensionId(player), position(player), requested.dimensionId(), spawn.describe());
        Optional<ServerLevel> target = arena(player.level().getServer());
        RimsArenaTeleport.Outcome outcome;
        if (target.isEmpty()) {
            outcome = RimsArenaTeleport.notAttempted(id, requested, where(player),
                    "the arena dimension is not loaded");
        } else {
            outcome = RimsArenaTeleport.attempt(id, requested, spawn.yaw(), spawn.pitch(),
                    new ArenaMover(player, target.get()));
        }
        if (spectator) {
            player.setGameMode(GameType.SPECTATOR);
        }
        if (outcome.moved()) {
            LOGGER.info("[RIMS] arena teleport done: {}", outcome.doneLine());
        } else {
            LOGGER.warn("[RIMS] arena teleport refused: {}", outcome.refusedLine());
        }
        return outcome;
    }

    /** The dimension and position of one player, for the teleport read-back. */
    private static RimsArenaTeleport.Place where(ServerPlayer player) {
        return new RimsArenaTeleport.Place(dimensionId(player), player.getX(), player.getY(),
                player.getZ());
    }

    /** The {@link RimsArenaTeleport.Mover} over one resolved arena level and the player to move. */
    private static final class ArenaMover implements RimsArenaTeleport.Mover {
        private final ServerPlayer player;
        private final ServerLevel target;

        ArenaMover(ServerPlayer player, ServerLevel target) {
            this.player = player;
            this.target = target;
        }

        @Override
        public boolean moveTo(RimsArenaTeleport.Place requested, float yaw, float pitch) {
            return player.teleportTo(target, requested.x(), requested.y(), requested.z(), Set.of(),
                    yaw, pitch, true);
        }

        @Override
        public RimsArenaTeleport.Place where() {
            return RimsArenaService.where(player);
        }
    }

    /** The dimension id of one player, for the arena log lines and the arena player count. */
    private static String dimensionId(ServerPlayer player) {
        return player.level().dimension().identifier().toString();
    }

    /** {@code x, y, z} of one player, so the before and after log lines can be compared. */
    private static String position(ServerPlayer player) {
        return player.getX() + ", " + player.getY() + ", " + player.getZ();
    }

    /**
     * Records one participant's pre-arena state exactly once, or reports that there was nothing new to
     * record.
     *
     * <p>Two situations deliberately record nothing: a participant who already has a snapshot - the
     * origin is the lobby state and a second {@code join} happens inside the arena - and a participant
     * who is already standing in the arena without one, because recording that state would make the
     * arena itself the origin and turn the restore into a no-op.</p>
     *
     * <p>The inventory image copies every slot the player has ({@code 36 + 4 + 1}); {@code ItemStack#copy}
     * detaches the saved stack from the live one, so emptying the inventory afterwards cannot empty the
     * snapshot.</p>
     *
     * @param player the participant about to be moved
     * @return {@code true} when a new snapshot was recorded
     */
    private static boolean capture(ServerPlayer player) {
        String id = RimsParticipantIds.of(player);
        if (SNAPSHOTS.contains(id)) {
            RimsArenaSnapshotStore.Snapshot<ItemStack[]> held = SNAPSHOTS.snapshot(id).orElse(null);
            LOGGER.info("[RIMS] arena snapshot kept for {}: a pre-arena record already exists (origin"
                    + " {})", id, held == null ? "unknown" : held.describe());
            return false;
        }
        Inventory inventory = player.getInventory();
        ItemStack[] items = RimsArenaInventory.capture(new LiveInventory(inventory), ItemStack[]::new);
        // A-06: the durable identity is the UUID, the roster id is only the current spelling of it.
        String uuid = player.getUUID().toString();
        int slots = items.length;
        RimsArenaSnapshotStore.Snapshot<ItemStack[]> snapshot = new RimsArenaSnapshotStore.Snapshot<>(
                dimensionId(player), player.getX(), player.getY(), player.getZ(),
                player.getYRot(), player.getXRot(), player.gameMode().name(), items, false);
        if (!SNAPSHOTS.captureIfAbsent(id, uuid, snapshot)) {
            return false;
        }
        // The one line an operator greps for when a round loses its snapshots.
        LOGGER.info("[RIMS] arena snapshot captured: player={} slots={} dim={} at {} mode={}",
                id, slots, snapshot.dimensionId(), position(player), snapshot.gameMode());
        if (inArena(player)) {
            LOGGER.warn("[RIMS] arena snapshot captured for {} although the player is already inside {}:"
                    + " that arena position is the origin this restore can return to", id,
                    RimsArenaPlacement.ARENA_DIMENSION_ID);
        }
        return true;
    }

    /**
     * Empties all {@link RimsArenaInventory#TOTAL_SLOTS} slots for the round - the 36 storage slots,
     * the 4 armour slots and the off-hand - called once per fresh snapshot, after the teleport
     * succeeded.
     *
     * @param player the participant who just entered the arena
     */
    private static void clearInventory(ServerPlayer player) {
        int cleared = clearSlots(player);
        LOGGER.info("[RIMS] arena backpack isolation: cleared {} slot(s) for {}"
                + " (36 storage + 4 armour + 1 off-hand)", cleared, RimsParticipantIds.of(player));
    }

    /**
     * Empties the {@link RimsArenaInventory#TOTAL_SLOTS} slots of one player without deciding why.
     *
     * <p>Both the isolation of an entry and the D-01 purge of a restore clear exactly this range, so
     * what a round takes away and what it refuses to hand back are the same slots.</p>
     *
     * @param player the player whose backpack is emptied
     * @return how many slots were written
     */
    private static int clearSlots(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        int cleared = RimsArenaInventory.clear(new LiveInventory(inventory));
        inventory.setSelectedItem(ItemStack.EMPTY);
        return cleared;
    }

    /**
     * Re-files a held record under the player's current name when it was captured under an older one.
     *
     * <p>A record that came back from the archive is keyed by the name it was captured under, while
     * the roster and every command use the current name. The UUID is what survives the rename, so a
     * reconnect is the moment to move the record: without this, a renamed participant would look like
     * a fresh player, their old record would stay orphaned, and a new capture would sit next to it.</p>
     *
     * @param player the player that just joined or is about to enter the arena
     */
    private static void resolveRekey(ServerPlayer player) {
        String current = RimsParticipantIds.of(player);
        String uuid = player.getUUID().toString();
        Optional<String> filed = SNAPSHOTS.idForUuid(uuid);
        if (filed.isEmpty() || filed.get().equals(current)) {
            return;
        }
        if (SNAPSHOTS.rekey(filed.get(), current)) {
            LOGGER.info("[RIMS] pre-arena snapshot re-filed for {}: captured as {}, same uuid {}",
                    current, filed.get(), uuid);
        } else {
            LOGGER.warn("[RIMS] pre-arena snapshot of {} is filed as {} for uuid {}, and could not be"
                    + " re-filed; the old record stays", current, filed.get(), uuid);
        }
    }

    /**
     * The live inventory of one player, viewed through the 41 slot numbers the image uses.
     *
     * <p>Nothing here asks the inventory for a slot count: {@code Inventory#getContainerSize()}
     * answers {@code 36} storage slots plus every equipment slot this server version maps - seven of
     * them, so {@code 43} - and a count that drifts is exactly what left the armour on a participant
     * who joined the arena. The pure {@link RimsArenaInventory} walks
     * {@link RimsArenaInventory#TOTAL_SLOTS} and this view only resolves those numbers.</p>
     */
    private record LiveInventory(Inventory inventory)
            implements RimsArenaInventory.Slots<ItemStack> {
        @Override
        public ItemStack get(int slot) {
            return inventory.getItem(slot);
        }

        @Override
        public ItemStack copy(int slot) {
            return inventory.getItem(slot).copy();
        }

        @Override
        public void set(int slot, ItemStack value) {
            inventory.setItem(slot, value);
        }

        @Override
        public boolean isEmpty(ItemStack value) {
            return value.isEmpty();
        }

        @Override
        public ItemStack empty() {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean addElsewhere(ItemStack value) {
            return inventory.add(value);
        }
    }

    /**
     * {@link RimsArenaRestore.Effects} over one {@link MinecraftServer}.
     *
     * <p>Every method resolves the participant by roster id on the call, so the three steps of one
     * restore always describe the same, current player even when that player reconnected in between. A
     * {@code null} server (shutdown) reports nobody online, which keeps a stop during shutdown a
     * warning instead of a crash.</p>
     *
     * <p>The purge runs before the item restore and empties exactly the {@code 41} slots the record
     * covers, so a participant leaves with nothing the round handed out. Item restore then follows
     * {@link RimsArenaSnapshotStore#placementFor}: a saved stack goes back into its own slot - the
     * ordinary case now that the backpack was purged, armour and off-hand included - moves to any
     * free slot when something else occupies it, and is dropped into the world at the origin, with a
     * warning, only when the inventory is full anyway.</p>
     */
    private static final class ArenaRestoreEffects implements RimsArenaRestore.Effects<ItemStack[]> {
        private final MinecraftServer server;

        ArenaRestoreEffects(MinecraftServer server) {
            this.server = server;
        }

        @Override
        public boolean online(String id) {
            return player(id) != null;
        }

        @Override
        public boolean restorable(String id) {
            ServerPlayer player = player(id);
            // A dead player is still online: their inventory is replaced by the respawn bookkeeping,
            // so writing the saved stacks into that body would lose exactly what a restore is for.
            return player != null && player.isAlive() && !player.isRemoved()
                    && player.getHealth() > 0.0F;
        }

        @Override
        public boolean purgeItems(String id) {
            ServerPlayer player = player(id);
            if (player == null) {
                return false;
            }
            try {
                int cleared = clearSlots(player);
                LOGGER.info("[RIMS] arena restore: discarded {} slot(s) of match loot for {} before the"
                        + " pre-arena image is handed back (the round's loot stays in the round)",
                        cleared, id);
                return true;
            } catch (RuntimeException failed) {
                LOGGER.warn("[RIMS] arena restore: discarding the match backpack threw for {}: {}",
                        id, failed.toString());
                return false;
            }
        }

        @Override
        public boolean restoreItems(String id, ItemStack[] items) {
            ServerPlayer player = player(id);
            if (player == null) {
                return false;
            }
            // Every saved slot is walked, armour and off-hand included, so the gear comes back on
            // the body instead of being crowded into a free storage slot.
            try {
                RimsArenaInventory.Restored restored = RimsArenaInventory.restore(
                        new LiveInventory(player.getInventory()), items,
                        stack -> player.drop(stack, false, Prediction.SERVER_ONLY));
                if (restored.dropped() > 0) {
                    // The position step already ran, so these stacks land at the origin, not in an arena
                    // the next resetArena would sweep.
                    LOGGER.warn("[RIMS] arena restore: {} saved stack(s) of {} no longer fit and were"
                            + " dropped at the origin ({})", restored.dropped(), id, restored.describe());
                }
                return true;
            } catch (RuntimeException failed) {
                LOGGER.warn("[RIMS] arena restore: handing the saved inventory back threw for {}: {}",
                        id, failed.toString());
                return false;
            }
        }

        @Override
        public boolean restorePosition(String id, String dimensionId, double x, double y, double z,
                float yaw, float pitch) {
            ServerPlayer player = player(id);
            if (player == null) {
                return false;
            }
            Identifier identifier = Identifier.tryParse(dimensionId);
            ServerLevel target = identifier == null || server == null
                    ? null
                    : server.getLevel(ResourceKey.create(Registries.DIMENSION, identifier));
            if (target == null) {
                LOGGER.warn("[RIMS] arena restore: origin dimension {} is not loaded for {}; the player"
                        + " stays at {} {}", dimensionId, id, dimensionId(player), position(player));
                return false;
            }
            try {
                return player.teleportTo(target, x, y, z, Set.of(), yaw, pitch, true);
            } catch (RuntimeException failed) {
                LOGGER.warn("[RIMS] arena restore: teleport to {} at {} threw for {}: {}",
                        dimensionId, x + ", " + y + ", " + z, id, failed.toString());
                return false;
            }
        }

        @Override
        public boolean restoreGameMode(String id, String gameMode) {
            ServerPlayer player = player(id);
            if (player == null) {
                return false;
            }
            try {
                player.setGameMode(gameType(gameMode));
                return true;
            } catch (RuntimeException failed) {
                LOGGER.warn("[RIMS] arena restore: re-applying game mode {} threw for {}: {}",
                        gameMode, id, failed.toString());
                return false;
            }
        }

        private ServerPlayer player(String id) {
            return server == null ? null : server.getPlayerList().getPlayerByName(id);
        }

    }

    /**
     * The {@link RimsArenaEntry.Participant} over one live {@link ServerPlayer}.
     *
     * <p>Every read and write goes through {@link #SNAPSHOTS} and the player at call time, so the
     * snapshot, the backpack and the game mode always describe the same participant.</p>
     */
    private static final class LiveEntry implements RimsArenaEntry.Participant {
        private final ServerPlayer player;
        private final String id;

        LiveEntry(ServerPlayer player) {
            this.player = player;
            this.id = RimsParticipantIds.of(player);
        }

        @Override
        public String dimensionId() {
            return RimsArenaService.dimensionId(player);
        }

        @Override
        public String gameMode() {
            return player.gameMode().name();
        }

        @Override
        public boolean hasSnapshot() {
            return SNAPSHOTS.contains(id);
        }

        @Override
        public boolean itemsIsolated() {
            return SNAPSHOTS.itemsIsolated(id);
        }

        @Override
        public boolean pendingRestore() {
            return SNAPSHOTS.restorePending(id);
        }

        @Override
        public void capture() {
            RimsArenaService.capture(player);
        }

        @Override
        public boolean moveToArena() {
            return teleport(player, RimsArenaPlacement.ARENA_SPAWN, false).moved();
        }

        @Override
        public void setGameMode(String mode) {
            GameType target = gameType(mode);
            LOGGER.info("[RIMS] arena entry: participant {} arrives as {} and fights as {}", id,
                    player.gameMode().name(), target.name());
            player.setGameMode(target);
        }

        @Override
        public void clearResidue() {
            int effects = player.getActiveEffects().size();
            if (effects > 0) {
                player.removeAllEffects();
                LOGGER.info("[RIMS] arena entry: removed {} lingering potion effect(s) from {}", effects,
                        id);
            }
            if (player.isOnFire()) {
                player.clearFire();
                LOGGER.info("[RIMS] arena entry: extinguished {}", id);
            }
        }

        @Override
        public void clearInventory() {
            RimsArenaService.clearInventory(player);
        }

        @Override
        public void markIsolated() {
            SNAPSHOTS.markItemsIsolated(id);
        }
    }

    /** The recorded mode name back to the enum; an unknown name falls back to SURVIVAL. */
    private static GameType gameType(String name) {
        for (GameType type : GameType.values()) {
            if (type.name().equals(name)) {
                return type;
            }
        }
        LOGGER.warn("[RIMS] arena restore: unknown game mode {}; falling back to SURVIVAL", name);
        return GameType.SURVIVAL;
    }
}
