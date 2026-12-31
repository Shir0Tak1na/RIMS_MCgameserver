package io.github.shir0tak1na.rims.spike.arena;

import static net.minecraft.commands.Commands.literal;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.TicketType;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.damagesource.DamageSource;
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
    private boolean guardEnabled;
    private final Map<UUID, Track> tracked = new HashMap<>();

    private record Track(ArenaId owner, double safeX, double safeY, double safeZ) {}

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
        ServerLivingEntityEvents.ALLOW_DAMAGE.register(this::allowDamage);
        ServerTickEvents.END_LEVEL_TICK.register(this::endWorldTick);
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, environment) -> dispatcher.register(literal("rimsarena")
                .executes(context -> help(context.getSource()))
                .then(literal("status").executes(context -> status(context.getSource())))
                .then(literal("scan").executes(context -> scan(context.getSource())))
                .then(literal("guard")
                        .then(literal("on").executes(context -> setGuard(context.getSource(), true)))
                        .then(literal("off").executes(context -> setGuard(context.getSource(), false))))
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
    private int setGuard(CommandSourceStack source, boolean enabled) {
        if (!requireOperator(source)) return 0;
        guardEnabled = enabled; tracked.clear();
        LOGGER.info("RIMS_GUARD mode enabled={} trackedReset=true policy=deny_cross_boundary_damage_from_owned_attacker,revert_owned_living_escape,remove_owned_nonliving_escape", enabled);
        source.sendSuccess(() -> Component.literal("[RIMS-ARENA] guard enabled=" + enabled), false);
        return 1;
    }

    /** Diagnostic guard: an owned damage source may not harm victims outside the same Arena. */
    private boolean allowDamage(LivingEntity victim, DamageSource source, float amount) {
        if (!guardEnabled || !(victim.level() instanceof ServerLevel level)) return true;
        MinecraftServer server = level.getServer();
        if (server.overworld() != level) return true;
        Entity attacker = source.getDirectEntity() != null ? source.getDirectEntity() : source.getEntity();
        if (victim.entityTags().contains("rims_probe")) {
            LOGGER.info("RIMS_GUARD damage_seen victim={}#{} victimOwner={} direct={} sourceEntity={} damageType={} amount={} sourcePos={}", victim.getType(), victim.getId(), ownership.ownerAt(OVERWORLD, victim.getX(), victim.getY(), victim.getZ()).map(c -> c.ownerInstanceId()).orElse("unowned"), source.getDirectEntity() == null ? "null" : source.getDirectEntity().getType() + "#" + source.getDirectEntity().getId(), source.getEntity() == null ? "null" : source.getEntity().getType() + "#" + source.getEntity().getId(), source.typeHolder().getRegisteredName(), amount, source.getSourcePosition());
        }
        double ax, az; String actor;
        if (attacker != null) { ax = attacker.getX(); az = attacker.getZ(); actor = attacker.getType() + "#" + attacker.getId(); }
        else { var p = source.getSourcePosition(); if (p == null) return true; ax = p.x(); az = p.z(); actor = "sourcePos"; }
        Optional<ArenaClaim> actorOwner = ownership.ownerAt(OVERWORLD, ax, attacker == null ? source.getSourcePosition().y() : attacker.getY(), az);
        if (actorOwner.isEmpty()) return true;
        Optional<ArenaClaim> victimOwner = ownership.ownerAt(OVERWORLD, victim.getX(), victim.getY(), victim.getZ());
        boolean allowed = victimOwner.isPresent() && victimOwner.get().id().equals(actorOwner.get().id());
        if (!allowed) LOGGER.warn("RIMS_GUARD damage_cancelled actor={} actorOwner={} victim={}#{} victimType={} victimPos=({},{},{}) victimOwner={} amount={} damageType={}", actor, actorOwner.get().ownerInstanceId(), victim.getScoreboardName(), victim.getId(), victim.getType(), victim.getX(), victim.getY(), victim.getZ(), victimOwner.map(ArenaClaim::ownerInstanceId).orElse("unowned"), amount, source.typeHolder().getRegisteredName());
        return allowed;
    }

    /** Diagnostic containment for tagged probes only: owned living revert last safe position, owned non-living discard on exit. */
    private void endWorldTick(ServerLevel level) {
        if (!guardEnabled || level.getServer().overworld() != level) return;
        List<Entity> probes = new ArrayList<>(); for (Entity entity : level.getAllEntities()) if (entity.entityTags().contains("rims_probe")) probes.add(entity);
        Set<UUID> seen = new HashSet<>();
        for (Entity entity : probes) {
            UUID uuid = entity.getUUID(); seen.add(uuid);
            Optional<ArenaClaim> current = ownership.ownerAt(OVERWORLD, entity.getX(), entity.getY(), entity.getZ());
            Track previous = tracked.get(uuid);
            if (previous == null) { if (current.isPresent()) tracked.put(uuid, new Track(current.get().id(), entity.getX(), entity.getY(), entity.getZ())); continue; }
            if (current.isPresent() && current.get().id().equals(previous.owner())) { tracked.put(uuid, new Track(previous.owner(), entity.getX(), entity.getY(), entity.getZ())); continue; }
            if (entity instanceof LivingEntity) {
                entity.teleportTo(previous.safeX(), previous.safeY(), previous.safeZ());
                LOGGER.warn("RIMS_GUARD living_reverted id={} type={} owner={} attempted=({},{},{}) currentOwner={} restored=({},{},{})", entity.getId(), entity.getType(), previous.owner(), entity.getX(), entity.getY(), entity.getZ(), current.map(c -> c.id().toString()).orElse("unowned"), previous.safeX(), previous.safeY(), previous.safeZ());
            } else {
                LOGGER.warn("RIMS_GUARD nonliving_removed id={} type={} owner={} attempted=({},{},{}) currentOwner={}", entity.getId(), entity.getType(), previous.owner(), entity.getX(), entity.getY(), entity.getZ(), current.map(c -> c.id().toString()).orElse("unowned"));
                entity.discard(); tracked.remove(uuid);
            }
        }
        tracked.keySet().retainAll(seen);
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
