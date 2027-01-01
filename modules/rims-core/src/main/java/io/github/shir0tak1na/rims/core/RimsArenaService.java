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
 * {@link #restoreParticipants} hand that state back, items before position and game mode. The records
 * are the memory-only {@link RimsArenaSnapshotStore}: a crash loses them, which is documented in
 * {@code KNOWN_LIMITS.md}.</p>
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
     *   <li>teleport to the arena spawn;</li>
     *   <li>empty the inventory, but only when the teleport happened: a refused teleport leaves the
     *       player in the world they were in and must not take their gear away.</li>
     * </ol>
     *
     * <p>A repeated join of the same participant, or a {@code /pubbgame go} that moves somebody who is
     * already inside the arena, keeps the first snapshot and never empties the inventory again, so the
     * lobby state cannot be overwritten by an arena state. A player who is already standing in the
     * arena without a snapshot - an operator teleport, for instance - is not recorded either.</p>
     *
     * @param player the player to move
     * @return {@code true} when the server moved the player into the arena
     */
    static boolean sendToArena(ServerPlayer player) {
        boolean recorded = capture(player);
        boolean moved = teleport(player, RimsArenaPlacement.ARENA_SPAWN, false);
        if (!moved) {
            if (recorded) {
                // Nothing was isolated, so nothing may be restored later; a kept snapshot would
                // hand the player a second copy of the inventory on the next leave.
                SNAPSHOTS.remove(RimsParticipantIds.of(player));
            }
            return false;
        }
        if (recorded) {
            clearInventory(player);
        }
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
        return teleport(player, RimsArenaPlacement.SPECTATOR_SPAWN, true);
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
     * @return how many participants were fully restored
     */
    static int restoreParticipants(MinecraftServer server, List<String> ids) {
        return RimsArenaRestore.restoreAll(SNAPSHOTS, ids, new ArenaRestoreEffects(server));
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

    private static boolean teleport(ServerPlayer player, RimsArenaPlacement.Spawn spawn, boolean spectator) {
        String id = RimsParticipantIds.of(player);
        LOGGER.info("[RIMS] arena teleport requested: player={} from={} at {} -> {} at {}",
                id, dimensionId(player), position(player), RimsArenaPlacement.ARENA_DIMENSION_ID,
                spawn.describe());
        Optional<ServerLevel> target = arena(player.level().getServer());
        boolean moved = false;
        if (target.isPresent()) {
            try {
                moved = player.teleportTo(target.get(), spawn.x(), spawn.y(), spawn.z(), Set.of(),
                        spawn.yaw(), spawn.pitch(), true);
            } catch (RuntimeException failed) {
                // A teleport that throws must not take the round down with it: warn and stay put.
                LOGGER.warn("[RIMS] arena teleport threw for player={} target={}: {}",
                        id, RimsArenaPlacement.ARENA_DIMENSION_ID, failed.toString());
                moved = false;
            }
        }
        if (spectator) {
            player.setGameMode(GameType.SPECTATOR);
        }
        if (moved) {
            LOGGER.info("[RIMS] arena teleport done: player={} now={} at {}",
                    id, dimensionId(player), position(player));
        } else if (target.isPresent()) {
            LOGGER.warn("[RIMS] arena teleport refused: player={} target={} at {}; player stays at {} {}",
                    id, RimsArenaPlacement.ARENA_DIMENSION_ID, spawn.describe(), dimensionId(player),
                    position(player));
        }
        return moved;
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
            LOGGER.debug("[RIMS] arena snapshot kept for {}: a pre-arena record already exists", id);
            return false;
        }
        if (inArena(player)) {
            LOGGER.debug("[RIMS] arena snapshot not recorded for {}: already inside {}",
                    id, RimsArenaPlacement.ARENA_DIMENSION_ID);
            return false;
        }
        Inventory inventory = player.getInventory();
        ItemStack[] items = new ItemStack[RimsArenaSnapshotStore.TOTAL_SLOTS];
        int slots = Math.min(items.length, inventory.getContainerSize());
        for (int slot = 0; slot < slots; slot++) {
            items[slot] = inventory.getItem(slot).copy();
        }
        RimsArenaSnapshotStore.Snapshot<ItemStack[]> snapshot = new RimsArenaSnapshotStore.Snapshot<>(
                dimensionId(player), player.getX(), player.getY(), player.getZ(),
                player.getYRot(), player.getXRot(), player.gameMode().name(), items);
        if (!SNAPSHOTS.captureIfAbsent(id, snapshot)) {
            return false;
        }
        LOGGER.info("[RIMS] arena snapshot recorded for {}: origin {} ({} inventory slot(s))",
                id, snapshot.describe(), slots);
        return true;
    }

    /**
     * Empties the whole player inventory for the round; called once per fresh snapshot, after the
     * teleport succeeded.
     *
     * @param player the participant who just entered the arena
     */
    private static void clearInventory(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            inventory.setItem(slot, ItemStack.EMPTY);
        }
        inventory.setSelectedItem(ItemStack.EMPTY);
        LOGGER.info("[RIMS] arena backpack isolation: cleared {} slot(s) for {}",
                inventory.getContainerSize(), RimsParticipantIds.of(player));
    }

    /**
     * {@link RimsArenaRestore.Effects} over one {@link MinecraftServer}.
     *
     * <p>Every method resolves the participant by roster id on the call, so the three steps of one
     * restore always describe the same, current player even when that player reconnected in between. A
     * {@code null} server (shutdown) reports nobody online, which keeps a stop during shutdown a
     * warning instead of a crash.</p>
     *
     * <p>Item restore follows {@link RimsArenaSnapshotStore#placementFor}: a saved stack goes back into
     * its own slot when that slot is free again, moves to any free slot when the participant filled it
     * up during the round, and is dropped into the world - with a warning - when the inventory is full.</p>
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
        public boolean restoreItems(String id, ItemStack[] items) {
            ServerPlayer player = player(id);
            if (player == null) {
                return false;
            }
            Inventory inventory = player.getInventory();
            int dropped = 0;
            for (int slot = 0; slot < items.length; slot++) {
                ItemStack stack = items[slot];
                if (stack == null || stack.isEmpty()) {
                    continue;
                }
                boolean ownSlotFree = slot < inventory.getContainerSize()
                        && inventory.getItem(slot).isEmpty();
                RimsArenaSnapshotStore.ItemPlacement placement =
                        RimsArenaSnapshotStore.placementFor(ownSlotFree, hasFreeSlot(inventory));
                if (placement == RimsArenaSnapshotStore.ItemPlacement.ORIGINAL_SLOT) {
                    inventory.setItem(slot, stack);
                    continue;
                }
                if (placement == RimsArenaSnapshotStore.ItemPlacement.OTHER_SLOT
                        && inventory.add(stack)) {
                    continue;
                }
                // The inventory is full: the saved stack goes back into the world instead of vanishing.
                player.drop(stack, false, Prediction.SERVER_ONLY);
                dropped++;
            }
            if (dropped > 0) {
                LOGGER.warn("[RIMS] arena restore: {} saved stack(s) of {} no longer fit and were dropped",
                        dropped, id);
            }
            return true;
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
            player.setGameMode(gameType(gameMode));
            return true;
        }

        private ServerPlayer player(String id) {
            return server == null ? null : server.getPlayerList().getPlayerByName(id);
        }

        private static boolean hasFreeSlot(Inventory inventory) {
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                if (inventory.getItem(slot).isEmpty()) {
                    return true;
                }
            }
            return false;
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
}
