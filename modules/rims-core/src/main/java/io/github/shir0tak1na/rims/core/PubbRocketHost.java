package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.games.pubb.rocket.PubbCobwebRules;
import io.github.shir0tak1na.rims.games.pubb.rocket.PubbRocketRules;
import java.util.HashSet;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Fires the seven rockets and applies their impacts.
 *
 * <h2>Carrier</h2>
 * <p>A rocket is a vanilla {@link Arrow} with no gravity, no pickup, a negligible base damage and a
 * tag naming its type. The arrow gives flight, chunk handling and hit detection for free; the impact
 * is ours, resolved once per projectile.</p>
 *
 * <h2>Impact</h2>
 * <p>The rules come from {@link PubbRocketRules} (transcribed from the legacy {@code impact/*}). The
 * effects are applied here: inventory drops, status effects, explosion damage, knockback, TNT and the
 * warp. The cobweb rocket is still NEEDS SPEC and only logs.</p>
 */
final class PubbRocketHost {
    private static final Logger LOGGER = LoggerFactory.getLogger(RimsCore.MOD_ID);

    /** Arrow speed in blocks per tick; a rocket flies straight for a short range. */
    private static final float ROCKET_SPEED = 2.5F;

    /** Tag prefix of a rocket arrow. */
    static final String TAG_PREFIX = "rims_rocket_";

    /** Projectiles whose impact was already resolved, so unload cannot double-fire. */
    private static final Set<UUID> RESOLVED = new HashSet<>();

    private PubbRocketHost() {
    }

    /**
     * Fires one rocket from a player's eyes along their view.
     *
     * @param shooter the shooter
     * @param type the rocket
     * @return the arrow that carries it, empty when it could not be spawned
     * @throws NullPointerException when an argument is {@code null}
     */
    static Optional<Arrow> fire(ServerPlayer shooter, PubbRocketRules.Type type) {
        Objects.requireNonNull(shooter, "shooter");
        Objects.requireNonNull(type, "type");
        ServerLevel level = (ServerLevel) shooter.level();
        Arrow arrow = EntityTypes.ARROW.create(level, EntitySpawnReason.COMMAND);
        if (arrow == null) {
            return Optional.empty();
        }
        arrow.setPos(shooter.getX(), shooter.getEyeY(), shooter.getZ());
        arrow.setOwner(shooter);
        arrow.setNoGravity(true);
        arrow.setBaseDamage(0.01D);
        arrow.setCritArrow(false);
        arrow.pickup = AbstractArrow.Pickup.DISALLOWED;
        arrow.addTag(TAG_PREFIX + type.name().toLowerCase(java.util.Locale.ROOT));
        arrow.shootFromRotation(shooter, shooter.getXRot(), shooter.getYRot(), 0.0F, ROCKET_SPEED, 0.0F);
        level.addFreshEntity(arrow);
        level.playSound(null, shooter.getX(), shooter.getY(), shooter.getZ(), SoundEvents.FIREWORK_ROCKET_LAUNCH,
                SoundSource.PLAYERS, 1.0F, 0.8F);
        return Optional.of(arrow);
    }

    /**
     * The rocket an arrow carries.
     *
     * @param arrow the projectile
     * @return the type, empty when the arrow is not a rocket
     * @throws NullPointerException when {@code arrow} is {@code null}
     */
    static Optional<PubbRocketRules.Type> typeOf(Entity arrow) {
        Objects.requireNonNull(arrow, "arrow");
        for (String tag : arrow.entityTags()) {
            Optional<PubbRocketRules.Type> type = PubbRocketRules.fromTag(tag);
            if (type.isPresent()) {
                return type;
            }
        }
        return Optional.empty();
    }

    /**
     * Resolves the impact of a rocket once.
     *
     * @param arrow the projectile that landed
     * @param type the rocket it carries
     * @param shooter the shooter, resolved from the arrow's owner
     */
    static void impact(Arrow arrow, PubbRocketRules.Type type, ServerPlayer shooter) {
        if (!RESOLVED.add(arrow.getUUID())) {
            return;
        }
        if (!(arrow.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 at = arrow.position();
        PubbRocketRules.Rule rule = PubbRocketRules.of(type);
        arrow.discard();
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 2.0F, 1.0F);
        switch (type) {
            case EMT -> {
                for (ServerPlayer player : playersWithin(level, at, rule.radius())) {
                    dropInventory(level, player);
                }
                push(level, at, rule.radius());
            }
            case SHOCKWAVE -> {
                for (ServerPlayer player : playersWithin(level, at, rule.radius())) {
                    player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 14, 9, true, false));
                    player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 14, 0, true, false));
                    player.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 14, 0, true, false));
                    player.hurtServer(level, level.damageSources().explosion(null, shooter), (float) rule.damage());
                }
                push(level, at, rule.radius());
            }
            case PURIFIER -> {
                for (ServerPlayer player : playersWithin(level, at, rule.radius())) {
                    player.removeAllEffects();
                }
            }
            case IMPACT -> {
                for (ServerPlayer player : playersWithin(level, at, rule.radius())) {
                    player.hurtServer(level, level.damageSources().explosion(null, shooter), (float) rule.damage());
                }
                push(level, at, 8);
            }
            case CLUSTER -> {
                for (double[] offset : new double[][] {{0.3, 0.0}, {-0.3, 0.0}, {0.0, 0.3}, {0.0, -0.3}}) {
                    PrimedTnt tnt = EntityTypes.TNT.create(level, EntitySpawnReason.COMMAND);
                    if (tnt == null) {
                        continue;
                    }
                    tnt.setPos(at.x, at.y, at.z);
                    tnt.setDeltaMovement(offset[0], 0.3D, offset[1]);
                    level.addFreshEntity(tnt);
                }
            }
            case WARP -> {
                // The warp is "where it hits, there you go": the shooter lands on the impact point, not
                // on a remembered safe spot.
                if (shooter != null) {
                    shooter.teleportTo(level, at.x, at.y, at.z, Set.of(), shooter.getYRot(),
                            shooter.getXRot(), false);
                }
            }
            case COBWEB -> {
                // The legacy rolls a thirty percent chance for every offset of a radius-four sphere and
                // skips the protected blocks (chests, spawners, command blocks).
                java.util.Random random = new java.util.Random(arrow.getUUID().getLeastSignificantBits());
                for (PubbCobwebRules.Offset offset : PubbCobwebRules.roll(random)) {
                    net.minecraft.core.BlockPos at2 = new net.minecraft.core.BlockPos(
                            (int) Math.floor(at.x) + offset.dx(),
                            (int) Math.floor(at.y) + offset.dy(),
                            (int) Math.floor(at.z) + offset.dz());
                    String blockId = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getKey(
                            level.getBlockState(at2).getBlock()).toString();
                    if (PubbCobwebRules.protectedBlock(blockId)) {
                        continue;
                    }
                    level.setBlock(at2, net.minecraft.world.level.block.Blocks.COBWEB.defaultBlockState(), 3);
                }
            }
        }
    }

    /** Drops every item of a player's inventory at their feet and empties it. */
    private static void dropInventory(ServerLevel level, ServerPlayer player) {
        net.minecraft.world.entity.player.Inventory inventory = player.getInventory();
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            net.minecraft.world.item.ItemStack stack = inventory.getItem(slot);
            if (!stack.isEmpty()) {
                net.minecraft.world.entity.item.ItemEntity dropped = new net.minecraft.world.entity.item.ItemEntity(
                        level, player.getX(), player.getY() + 0.5D, player.getZ(), stack.copy());
                level.addFreshEntity(dropped);
            }
        }
        inventory.clearContent();
    }

    /** Players within a radius of a point. */
    private static Set<ServerPlayer> playersWithin(ServerLevel level, Vec3 at, int radius) {
        AABB box = new AABB(at, at).inflate(radius);
        return new HashSet<>(level.getEntitiesOfClass(ServerPlayer.class, box));
    }

    /** Pushes every living entity away from a point. */
    private static void push(ServerLevel level, Vec3 at, int radius) {
        AABB box = new AABB(at, at).inflate(radius);
        for (LivingEntity entity : level.getEntitiesOfClass(LivingEntity.class, box)) {
            Vec3 away = entity.position().subtract(at);
            double length = away.length();
            if (length < 0.001D) {
                continue;
            }
            entity.push(away.x / length * 1.2D, 0.6D, away.z / length * 1.2D);
        }
    }
}
