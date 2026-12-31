package io.github.shir0tak1na.rims.spike.arena;

import static net.minecraft.commands.Commands.literal;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.TicketType;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ChunkPos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Diagnostic entrypoint for the isolated RFM-010 experiment. Never bundled into production. */
public final class RimsArenaSpikeMod implements ModInitializer {
    public static final String MOD_ID = "rims-rfm010-spike";
    private static final Logger LOGGER = LoggerFactory.getLogger("rims-rfm010");
    /** Deliberately non-persistent, load+simulation ticket type owned by this isolated experiment only. */
    private static final TicketType ARENA_TICKET = new TicketType(TicketType.NO_TIMEOUT, TicketType.FLAG_LOADING | TicketType.FLAG_SIMULATION);
    private static final DimensionKey OVERWORLD = DimensionKey.parse("minecraft:overworld");
    // Wide ticket halo: ownership stays 5x5, external ring is loaded and entity-ticking for boundary probes.
    private static final int RADIUS = 5;
    private final ArenaOwnershipIndex ownership = new ArenaOwnershipIndex();
    private final Map<ArenaId, Lease> leases = new LinkedHashMap<>();

    private record Definition(ArenaId id, String owner, int centerChunkX, int centerChunkZ, ArenaBounds bounds) {
        ChunkPos center() { return new ChunkPos(centerChunkX, centerChunkZ); }
    }
    private record Lease(Definition definition, int level) {}

    /** Three fixed 80x80 block arenas: two far apart in +XZ, one in negative chunk coordinates. */
    private static Definition definition(String key) {
        return switch (key) {
            case "a" -> new Definition(new ArenaId("rims-spike", "arena_a"), "instance-alpha", 100, 100, footprint(98, 102));
            case "b" -> new Definition(new ArenaId("rims-spike", "arena_b"), "instance-beta", 130, 130, footprint(128, 132));
            case "c" -> new Definition(new ArenaId("rims-spike", "arena_negative"), "instance-gamma", -10, -10, footprint(-12, -8));
            default -> null;
        };
    }
    private static ArenaBounds footprint(int minChunk, int maxChunk) {
        long min = (long) minChunk * 16L, maxInclusive = (long) maxChunk * 16L + 15L;
        return ArenaBounds.ofInclusive(OVERWORLD, min, -64, min, maxInclusive, 319, maxInclusive);
    }

    @Override public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> dispatcher.register(literal("rimsarena")
                .executes(context -> help(context.getSource()))
                .then(literal("status").executes(context -> status(context.getSource())))
                .then(literal("scan").executes(context -> scan(context.getSource())))
                .then(literal("acquire")
                        .then(literal("a").executes(context -> acquire(context.getSource(), "a")))
                        .then(literal("b").executes(context -> acquire(context.getSource(), "b")))
                        .then(literal("c").executes(context -> acquire(context.getSource(), "c"))))
                .then(literal("release")
                        .then(literal("a").executes(context -> release(context.getSource(), "a")))
                        .then(literal("b").executes(context -> release(context.getSource(), "b")))
                        .then(literal("c").executes(context -> release(context.getSource(), "c"))))
                .then(literal("reset").executes(context -> reset(context.getSource())))));
        LOGGER.info("RIMS_ARENA RFM-010 initialized modId={} ticketType={} radius={}", MOD_ID, ARENA_TICKET, RADIUS);
    }

    private int help(CommandSourceStack source) {
        source.sendSuccess(() -> Component.literal("[RIMS-ARENA] /rimsarena status | acquire a|b|c | release a|b|c | reset"), false);
        return 1;
    }
    private boolean requireOperator(CommandSourceStack source) {
        if (source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) return true;
        source.sendFailure(Component.literal("[RIMS-ARENA] Operator permission required."));
        return false;
    }
    private int acquire(CommandSourceStack source, String key) {
        if (!requireOperator(source)) return 0;
        Definition def = definition(key);
        if (leases.containsKey(def.id())) { LOGGER.info("RIMS_ARENA acquire id={} result=ALREADY_HELD", def.id()); return 0; }
        try { ownership.register(def.id(), def.owner(), def.bounds()); }
        catch (ArenaConflictException conflict) { LOGGER.warn("RIMS_ARENA acquire id={} result=REJECTED code={} msg={}", def.id(), conflict.code(), conflict.getMessage()); return 0; }
        MinecraftServer server = source.getServer();
        ServerChunkCache chunks = server.overworld().getChunkSource();
        chunks.addTicketWithRadius(ARENA_TICKET, def.center(), RADIUS);
        int level = 33 - RADIUS;
        leases.put(def.id(), new Lease(def, level));
        LOGGER.info("RIMS_ARENA acquire id={} owner={} centerChunk=({},{}) radius={} expectedTicketLevel={} bounds=[{},{}]x[{},{}]x{},{} ticketType={} persist={} hasActiveTickets={}",
                def.id(), def.owner(), def.centerChunkX(), def.centerChunkZ(), RADIUS, level, def.bounds().minX(), def.bounds().maxExclusiveX(), def.bounds().minZ(), def.bounds().maxExclusiveZ(), def.bounds().minY(), def.bounds().maxExclusiveY(), ARENA_TICKET, ARENA_TICKET.persist(), chunks.hasActiveTickets());
        source.sendSuccess(() -> Component.literal("[RIMS-ARENA] acquired " + def.id() + " centerChunk=(" + def.centerChunkX() + "," + def.centerChunkZ() + ") radius=" + RADIUS), false);
        return 1;
    }
    private int release(CommandSourceStack source, String key) {
        if (!requireOperator(source)) return 0;
        return release(source.getServer(), definition(key)) ? 1 : 0;
    }
    private boolean release(MinecraftServer server, Definition def) {
        Lease lease = leases.remove(def.id());
        if (lease == null) { LOGGER.info("RIMS_ARENA release id={} result=ALREADY_RELEASED", def.id()); return false; }
        server.overworld().getChunkSource().removeTicketWithRadius(ARENA_TICKET, def.center(), RADIUS);
        ownership.release(def.id());
        LOGGER.info("RIMS_ARENA release id={} centerChunk=({},{}) radius={} indexSize={} remainingLeases={}", def.id(), def.centerChunkX(), def.centerChunkZ(), RADIUS, ownership.size(), leases.size());
        return true;
    }
    private int reset(CommandSourceStack source) {
        if (!requireOperator(source)) return 0;
        for (String key : List.of("a", "b", "c")) release(source.getServer(), definition(key));
        LOGGER.info("RIMS_ARENA reset complete indexSize={} leases={}", ownership.size(), leases.size());
        return 1;
    }
    private int status(CommandSourceStack source) {
        MinecraftServer server = source.getServer();
        ServerChunkCache chunks = server.overworld().getChunkSource();
        LOGGER.info("RIMS_ARENA status begin leases={} indexSize={} hasActiveTickets={}", leases.size(), ownership.size(), chunks.hasActiveTickets());
        for (String key : List.of("a", "b", "c")) statusOne(server, chunks, definition(key));
        LOGGER.info("RIMS_ARENA status end leases={} indexSize={}", leases.size(), ownership.size());
        source.sendSuccess(() -> Component.literal("[RIMS-ARENA] status written to server log: leases=" + leases.size() + " index=" + ownership.size()), false);
        return 1;
    }
    private int scan(CommandSourceStack source) {
        for (Entity entity : source.getServer().overworld().getAllEntities()) {
            if (!entity.entityTags().contains("rims_probe")) continue;
            var owner = ownership.ownerAt(OVERWORLD, entity.getX(), entity.getY(), entity.getZ());
            double health = entity instanceof LivingEntity living ? living.getHealth() : -1.0;
            LOGGER.info("RIMS_ARENA entity id={} uuid={} type={} x={} y={} z={} health={} owner={} removed={}", entity.getId(), entity.getUUID(), entity.getType(), entity.getX(), entity.getY(), entity.getZ(), health, owner.map(ArenaClaim::ownerInstanceId).orElse("unowned"), entity.isRemoved());
        }
        LOGGER.info("RIMS_ARENA scan complete");
        return 1;
    }

    private void statusOne(MinecraftServer server, ServerChunkCache chunks, Definition def) {
        ChunkCoordinate first = def.bounds().minChunk(), last = def.bounds().maxChunk(); int loaded = 0; List<String> loadedChunks = new ArrayList<>();
        for (int cx = first.x(); cx <= last.x(); cx++) for (int cz = first.z(); cz <= last.z(); cz++) if (chunks.getChunkNow(cx, cz) != null) { loaded++; loadedChunks.add(cx + "," + cz); }
        int expected = (last.x() - first.x() + 1) * (last.z() - first.z() + 1);
        Lease lease = leases.get(def.id());
        var owner = ownership.ownerAt(OVERWORLD, (double) def.centerChunkX() * 16 + 8, 70.0, (double) def.centerChunkZ() * 16 + 8);
        String debug = chunks.getChunkDebugData(def.center());
        LOGGER.info("RIMS_ARENA status id={} leaseHeld={} owner={} footprintLoaded={}/{} loadedChunks={} centerOwner={} intrinsicTicket={} centerDebug=[{}]",
                def.id(), lease != null, lease == null ? "none" : lease.definition().owner(), loaded, expected, loadedChunks, owner.map(ArenaClaim::ownerInstanceId).orElse("unowned"), loaded == expected && expected > 0, debug);
    }
}
