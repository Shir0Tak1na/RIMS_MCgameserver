package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.games.pubb.trap.PubbTrapField;
import io.github.shir0tak1na.rims.games.pubb.trap.PubbTrapRules;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Runs the four traps: placement, arming and the world effects.
 *
 * <p>The field model ({@link PubbTrapField}) decides when a trap fires and at whom; this host places
 * the trap at the player's feet, feeds the alive players in and applies the legacy effects.</p>
 */
final class RimsTrapHost {
    private static final Logger LOGGER = LoggerFactory.getLogger(RimsCore.MOD_ID);

    /** Radius of the pitfall's pit, the legacy 7x7. */
    private static final int PIT_RADIUS = 3;

    /** How far below the trap the pit is carved, the legacy {@code ~-5}. */
    private static final int PIT_DEPTH = 5;

    private static final PubbTrapField FIELD = new PubbTrapField();

    private RimsTrapHost() {
    }

    /**
     * Places one trap at the player's feet.
     *
     * @param player the placer
     * @param type the trap
     * @return the placed trap
     * @throws NullPointerException when an argument is {@code null}
     */
    static PubbTrapField.Trap place(ServerPlayer player, PubbTrapRules.Type type) {
        Objects.requireNonNull(player, "player");
        Objects.requireNonNull(type, "type");
        PubbTrapField.Trap trap = FIELD.place(type, player.getBlockX(), player.getBlockY(),
                player.getBlockZ(), player.getStringUUID());
        LOGGER.info("[RIMS] trap placed: {} at {},{},{} by {}", type, trap.x(), trap.y(), trap.z(),
                player.getName().getString());
        return trap;
    }

    /**
     * Advances the traps one tick and applies the triggers.
     *
     * @param server the running server
     */
    static void tick(MinecraftServer server) {
        Objects.requireNonNull(server, "server");
        if (FIELD.size() == 0) {
            return;
        }
        Optional<ServerLevel> arena = RimsArenaService.arena(server);
        if (arena.isEmpty()) {
            return;
        }
        ServerLevel level = arena.get();
        List<PubbTrapField.Viewer> viewers = new ArrayList<>();
        for (ServerPlayer player : level.players()) {
            if (player.isSpectator() || player.isCreative()) {
                continue;
            }
            viewers.add(new PubbTrapField.Viewer(player.getStringUUID(), player.getX(), player.getZ()));
        }
        for (PubbTrapField.Triggered triggered : FIELD.tick(viewers)) {
            apply(level, triggered);
        }
    }

    /** Applies one trap's legacy effect. */
    private static void apply(ServerLevel level, PubbTrapField.Triggered triggered) {
        PubbTrapField.Trap trap = triggered.trap();
        ServerPlayer victim = level.getServer().getPlayerList().getPlayer(
                java.util.UUID.fromString(triggered.viewer().id()));
        LOGGER.info("[RIMS] trap triggered: {} by {}", trap.type(), triggered.viewer().id());
        switch (trap.type()) {
            case MINE -> level.explode(null, trap.x() + 0.5D, trap.y() + 0.5D, trap.z() + 0.5D, 4.0F,
                    Level.ExplosionInteraction.BLOCK);
            case PITFALL -> carvePit(level, trap.x(), trap.y(), trap.z());
            case DREAD -> {
                if (victim != null) {
                    victim.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 42, 0, true, false));
                    victim.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 42, 0, true, false));
                    victim.addEffect(new MobEffectInstance(MobEffects.MINING_FATIGUE, 42, 0, true, false));
                    victim.addEffect(new MobEffectInstance(MobEffects.NAUSEA, 42, 0, true, false));
                }
            }
            case REVEAL -> {
                if (victim != null) {
                    victim.addEffect(new MobEffectInstance(MobEffects.GLOWING, 40, 0, true, false));
                    victim.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 40, 0, true, false));
                }
            }
        }
    }

    /** The legacy 7x7 pit five blocks down; bedrock and air are left alone. */
    private static void carvePit(ServerLevel level, int x, int y, int z) {
        int pitY = y - PIT_DEPTH;
        for (int dx = -PIT_RADIUS; dx <= PIT_RADIUS; dx++) {
            for (int dz = -PIT_RADIUS; dz <= PIT_RADIUS; dz++) {
                BlockPos pos = new BlockPos(x + dx, pitY, z + dz);
                if (level.getBlockState(pos).is(Blocks.BEDROCK)) {
                    continue;
                }
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
            }
        }
    }

    /**
     * Removes every trap a player placed.
     *
     * @param ownerId the placer id
     * @return how many traps were removed
     */
    static int removeOwner(String ownerId) {
        return FIELD.removeOwner(ownerId);
    }

    /** {@code traps=..} for the status line. */
    static String status() {
        return "traps=" + FIELD.size();
    }

    /** Drops every trap, e.g. when the round ends. */
    static void clear() {
        FIELD.clear();
    }
}
