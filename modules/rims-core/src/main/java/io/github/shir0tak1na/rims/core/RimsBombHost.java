package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.games.pubb.zone.PubbBombRun;
import io.github.shir0tak1na.rims.games.pubb.zone.PubbFinalDrops;
import io.github.shir0tak1na.rims.games.pubb.zone.PubbZoneRun;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.projectile.throwableitemprojectile.ThrownSplashPotion;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.core.component.DataComponents;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Runs the bombardment and the final-phase airdrop in the world.
 *
 * <p>The timing and the kinds are the pure models ({@link PubbBombRun}, {@link PubbFinalDrops}); this
 * host only spawns the entities the models ask for, from y=320 with a downward motion, and only when
 * the round is running.</p>
 */
final class RimsBombHost {
    private static final Logger LOGGER = LoggerFactory.getLogger(RimsCore.MOD_ID);

    /** Height the drops fall from, the legacy y=320. */
    private static final double DROP_HEIGHT = 320.0D;

    /** Downward motion of a drop, the legacy {@code Motion:[0,-1.2,0]}. */
    private static final double DROP_FALL = -1.2D;

    private static PubbBombRun bomb;
    private static boolean finalActive;
    private static long finalSeed;
    private static int finalElapsed;
    private static int finalUntilNext;

    private RimsBombHost() {
    }

    /**
     * Plans one bombardment against the current ring.
     *
     * @param server the running server
     * @param seed the planning seed
     * @return {@code true} when a bombardment was scheduled
     */
    static boolean startBomb(MinecraftServer server, long seed) {
        Objects.requireNonNull(server, "server");
        int ring = 240;
        int centerX = 0;
        int centerZ = 0;
        Optional<PubbZoneRun> zone = RimsZoneHost.current();
        if (zone.isPresent() && !zone.get().finished()) {
            ring = zone.get().ring().sizeBlocks();
            centerX = zone.get().ring().centerBlockX();
            centerZ = zone.get().ring().centerBlockZ();
        }
        bomb = PubbBombRun.start(seed);
        boolean planned = bomb.plan(ring, 900, centerX, centerZ);
        LOGGER.info("[RIMS] bombardment {}: ring={} centre={},{}",
                planned ? "planned" : "cancelled (ring too small)", ring, centerX, centerZ);
        return planned;
    }

    /**
     * Starts the final-phase airdrop over the whole map.
     *
     * @param server the running server
     * @param seed the drop seed
     * @return {@code true} when it started
     */
    static boolean startFinal(MinecraftServer server, long seed) {
        Objects.requireNonNull(server, "server");
        if (RimsArenaService.arena(server).isEmpty()) {
            return false;
        }
        finalActive = true;
        finalSeed = seed;
        finalElapsed = 0;
        finalUntilNext = PubbFinalDrops.START_INTERVAL_TICKS;
        LOGGER.info("[RIMS] final airdrop started: seed={} interval={}", seed, finalUntilNext);
        return true;
    }

    /**
     * Advances the bombardment and the final airdrop one tick.
     *
     * @param server the running server
     */
    static void tick(MinecraftServer server) {
        Objects.requireNonNull(server, "server");
        Optional<ServerLevel> arena = RimsArenaService.arena(server);
        if (arena.isEmpty()) {
            return;
        }
        ServerLevel level = arena.get();
        if (bomb != null) {
            bomb.tick();
            bomb.pollDrop().ifPresent(drop -> spawn(level, drop.x(), drop.z(), drop.kind()));
        }
        if (finalActive) {
            finalElapsed++;
            if (finalElapsed >= finalUntilNext) {
                finalUntilNext = finalElapsed + PubbFinalDrops.intervalAt(finalElapsed);
                PubbFinalDrops.Drop drop = PubbFinalDrops.next(new Random(finalSeed + finalElapsed));
                spawnFinal(level, drop);
            }
        }
    }

    /**
     * Stops both drops.
     *
     * @return {@code true} when something was running
     */
    static boolean stop() {
        boolean had = bomb != null || finalActive;
        bomb = null;
        finalActive = false;
        return had;
    }

    /** {@code bomb=.. state=.. final=..} for the status line. */
    static String status() {
        String bombState = bomb == null ? "none" : bomb.state() + "/" + bomb.countdown();
        return "drops: bomb=" + bombState + " final=" + (finalActive ? "active" : "off");
    }

    /** Spawns one bombardment drop. */
    private static void spawn(ServerLevel level, int x, int z, PubbBombRun.Kind kind) {
        if (kind == PubbBombRun.Kind.TNT) {
            spawnEntity(level, EntityTypes.TNT, x, z);
        } else {
            spawnEntity(level, EntityTypes.FIREBALL, x, z);
        }
    }

    /** Spawns one final-phase drop. */
    private static void spawnFinal(ServerLevel level, PubbFinalDrops.Drop drop) {
        switch (drop.kind()) {
            case TNT -> spawnEntity(level, EntityTypes.TNT, drop.x(), drop.z());
            case WITHER_SKULL -> spawnEntity(level, EntityTypes.WITHER_SKULL, drop.x(), drop.z());
            case DRAGON_FIREBALL -> spawnEntity(level, EntityTypes.DRAGON_FIREBALL, drop.x(), drop.z());
            case WITHER -> spawnEntity(level, EntityTypes.WITHER, drop.x(), drop.z());
            case GHAST -> spawnEntity(level, EntityTypes.GHAST, drop.x(), drop.z());
            case HARMING_POTION -> spawnPotion(level, drop.x(), drop.z(),
                    PotionContents.EMPTY.withPotion(Potions.HARMING));
            case LEVITATION_POTION -> spawnPotion(level, drop.x(), drop.z(),
                    new PotionContents(Optional.empty(), Optional.empty(),
                            List.of(new MobEffectInstance(MobEffects.LEVITATION, 200, 0)), Optional.empty()));
        }
    }

    /** One splash potion of the given contents, falling from the drop height. */
    private static void spawnPotion(ServerLevel level, int x, int z, PotionContents contents) {
        ThrownSplashPotion potion = EntityTypes.SPLASH_POTION.create(level, EntitySpawnReason.COMMAND);
        if (potion == null) {
            return;
        }
        ItemStack stack = new ItemStack(Items.SPLASH_POTION);
        stack.set(DataComponents.POTION_CONTENTS, contents);
        potion.setItem(stack);
        potion.setPos(x + 0.5D, DROP_HEIGHT, z + 0.5D);
        potion.setDeltaMovement(0.0D, DROP_FALL, 0.0D);
        level.addFreshEntity(potion);
    }

    /** One entity spawned at the drop height with the legacy downward motion. */
    private static <T extends net.minecraft.world.entity.Entity> void spawnEntity(
            ServerLevel level, net.minecraft.world.entity.EntityType<T> type, int x, int z) {
        T entity = type.create(level, EntitySpawnReason.COMMAND);
        if (entity == null) {
            return;
        }
        entity.setPos(x + 0.5D, DROP_HEIGHT, z + 0.5D);
        entity.setDeltaMovement(0.0D, DROP_FALL, 0.0D);
        level.addFreshEntity(entity);
    }
}
