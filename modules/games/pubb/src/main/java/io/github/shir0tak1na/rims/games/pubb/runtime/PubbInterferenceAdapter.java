package io.github.shir0tak1na.rims.games.pubb.runtime;

import io.github.shir0tak1na.rims.games.pubb.items.PubbInterferenceRules;
import io.github.shir0tak1na.rims.games.pubb.items.PubbInterferenceRules.Tool;
import io.github.shir0tak1na.rims.games.pubb.items.PubbInterferenceTools;
import io.github.shir0tak1na.rims.games.pubb.items.PubbProjectileWeapons;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.random.RandomGenerator;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.util.Prediction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Fabric/server-thread adapter that applies the six PUBB interference weapons to real online
 * player inventories after a valid hit. Pure rule parity lives in the items package.
 */
public final class PubbInterferenceAdapter {
    private static final Logger LOGGER = LoggerFactory.getLogger("rims-pubb");
    private static final int STORAGE_SLOTS = 36;
    private static final int ARMORY_SLOTS = 40;

    /**
     * Whether the three Fabric listeners were already registered.
     *
     * <p>Fabric has no unregister for these events, so a second {@link #install} inside one JVM would
     * double every callback - every hit would apply the tool twice. The flag makes the install
     * one-shot and lets a reload log the refusal instead of corrupting the round.</p>
     */
    private static boolean installed;

    /**
     * Resolves the attacker's main hand to a weapon, when that hit may use one at all.
     *
     * <p>The attacker half of the round gate lives behind this port: the resolver sees the attacker -
     * and nothing else - so it can refuse a lobby swing, an eliminated participant or a hit outside
     * {@code rims:arena} before any inventory is touched. The composition root installs the real gate;
     * the item tables stay here.</p>
     */
    @FunctionalInterface public interface ToolResolver { Optional<Tool> resolve(ServerPlayer attacker, ItemStack attackerMainhand); }
    public record Applied(boolean changed, String effect, List<ItemStack> drops) { public Applied { drops = List.copyOf(drops); } }

    private PubbInterferenceAdapter() {}

    /**
     * Must be called once during server mod initialization; callbacks run on the server thread.
     *
     * <p>{@code targetFilter} is the victim half of the round gate: the adapter sees the victim, so the
     * composition root hands in the rule that decides whether that victim may be interfered with at
     * all. A refused victim is silent - the hit stays a plain hit - and the tool is never applied.</p>
     *
     * @param resolver attacker-side tool resolution, already gated by the round
     * @param targetFilter whether one victim may be interfered with right now
     */
    public static boolean install(ToolResolver resolver, Predicate<ServerPlayer> attackerFilter,
            Predicate<ServerPlayer> targetFilter, Supplier<PubbRuntime> runtime) {
        Objects.requireNonNull(runtime, "runtime");
        if (installed) {
            LOGGER.warn("PUBB interference adapter is already installed; the repeated install is ignored"
                    + " (Fabric cannot unregister these listeners, a second one would double every hit)");
            return false;
        }
        installed = true;
        ServerLivingEntityEvents.AFTER_DAMAGE.register((victim, source, baseDamage, damageTaken, blocked) -> onAfterDamage(resolver, attackerFilter, targetFilter, runtime, victim, source, damageTaken, blocked));
        // R-001: a projectile carries the weapon that fired it. The identity is captured when the
        // projectile appears and dropped when it unloads, so nothing survives the shot.
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> onProjectileSpawned(resolver, runtime, entity, world));
        ServerEntityEvents.ENTITY_UNLOAD.register((entity, world) -> {
            PubbRuntime current = runtime.get();
            if (current != null && !current.closed()) {
                current.projectiles().forgotten(entity.getUUID());
            }
        });
        LOGGER.info("PUBB interference adapter installed: pollution/erosion/shuffler/qilin/corruption/disarm active,"
                + " gated to alive participants inside the arena during a running round;"
                + " projectile hits use the weapon recorded at fire time;"
                + " per-server state lives in PubbRuntime");
        return true;
    }

    /**
     * Records which weapon a freshly spawned projectile belongs to.
     *
     * <p>Only a projectile that was just spawned is a shot: an entity loaded from disk is not one, and
     * its owner's current hand says nothing about it. A projectile with no player owner (a dispenser,
     * a skeleton) records nothing and therefore stays a plain hit.</p>
     *
     * @param resolver attacker-side tool resolution, already gated by the round
     * @param entity the entity that appeared
     * @param world the level it appeared in
     */
    static void onProjectileSpawned(ToolResolver resolver, Supplier<PubbRuntime> runtime, Entity entity,
            ServerLevel world) {
        PubbRuntime current = runtime.get();
        if (current == null || current.closed()) return;
        if (!(entity instanceof Projectile projectile) || projectile.tickCount > 1) return;
        if (!(projectile.getOwner() instanceof ServerPlayer shooter)) {
            current.projectiles().forgotten(projectile.getUUID());
            return;
        }
        Optional<Tool> tool = resolver.resolve(shooter, shooter.getMainHandItem());
        if (tool.isEmpty()) {
            // No RIMS weapon in hand: forget a stale record so a reused id cannot inherit one.
            current.projectiles().forgotten(projectile.getUUID());
            return;
        }
        long tick = world.getServer() == null ? 0L : world.getServer().getTickCount();
        current.projectiles().fired(projectile.getUUID(), shooter.getUUID(), tool.get(), tick);
        LOGGER.debug("PUBB projectile armed projectile={} shooter={} tool={}",
                projectile.getUUID(), shooter.getScoreboardName(), tool.get());
    }

    static void onAfterDamage(ToolResolver resolver, Predicate<ServerPlayer> attackerFilter,
            Predicate<ServerPlayer> targetFilter, Supplier<PubbRuntime> runtime, LivingEntity victim,
            DamageSource source, float damageTaken, boolean blocked) {
        if (blocked || damageTaken <= 0f || !(victim instanceof ServerPlayer target)) return;
        if (!(source.getEntity() instanceof ServerPlayer attacker) || attacker == target) return;
        PubbRuntime current = runtime.get();
        if (current == null || current.closed()) return;
        // R-001: a projectile hit is resolved from the shot, a melee hit from the hand.
        Entity direct = source.getDirectEntity();
        boolean projectile = direct instanceof Projectile;
        long tick = attacker.level().getServer() == null ? 0L : attacker.level().getServer().getTickCount();
        Optional<Tool> shotTool = projectile && direct != null
                ? current.projectiles().toolOf(direct.getUUID(), tick)
                : Optional.empty();
        Optional<Tool> tool = PubbInterferenceRules.hitTool(projectile, shotTool,
                resolver.resolve(attacker, attacker.getMainHandItem()));
        if (tool.isEmpty()) return;
        // The shooter half of the gate, re-checked at the moment the hit lands: an arrow that arrives
        // after its shooter was eliminated, quit or left the arena is a plain hit.
        if (!attackerFilter.test(attacker)) return;
        // Victim half of the same gate: a lobby player, an operator or an eliminated spectator is never
        // polluted, eroded, shuffled, disarmed or corrupted.
        if (!targetFilter.test(target)) return;
        Applied result = apply(tool.get(), attacker, target, java.util.concurrent.ThreadLocalRandom.current());
        if (result.changed()) {
            LOGGER.info("PUBB interference tool={} attacker={} target={} effect={} drops={}",
                    tool.get(), attacker.getScoreboardName(), target.getScoreboardName(), result.effect(), result.drops().size());
        }
    }

    /** Applies one tool to the real player slots; anything that cannot fit is dropped as an item entity. */
    public static Applied apply(Tool tool, ServerPlayer attacker, ServerPlayer target, RandomGenerator random) {
        Inventory inventory = target.getInventory();
        List<ItemStack> drops = new ArrayList<>();
        switch (tool) {
            case POLLUTION_SWORD: {
                ItemStack pane = new ItemStack(Items.STAINED_GLASS_PANE.lightGray(), 1);
                pane.set(DataComponents.MAX_STACK_SIZE, PubbInterferenceTools.POLLUTION_PANE_MAX_STACK_SIZE);
                if (!inventory.add(pane)) { drops.add(pane.copy()); target.drop(pane, false, Prediction.SERVER_ONLY); }
                return new Applied(true, "pollute", drops);
            }
            case EROSION_SWORD: {
                int start = random.nextInt(STORAGE_SLOTS);
                for (int offset = 0; offset < STORAGE_SLOTS; offset++) {
                    int index = (start + offset) % STORAGE_SLOTS;
                    ItemStack stack = inventory.getItem(index);
                    if (stack.isEmpty()) continue;
                    stack.shrink(1);
                    if (stack.isEmpty()) inventory.setItem(index, ItemStack.EMPTY); else inventory.setItem(index, stack);
                    return new Applied(true, "erode", drops);
                }
                return new Applied(false, "noop_empty", drops);
            }
            case TIDY_MASTER: {
                for (int round = 0; round < PubbInterferenceTools.TIDY_SWAP_ROUNDS; round++) {
                    int[] pair = PubbInterferenceTools.swapPair(random, STORAGE_SLOTS);
                    ItemStack first = inventory.getItem(pair[0]).copy();
                    ItemStack second = inventory.getItem(pair[1]).copy();
                    inventory.setItem(pair[0], second);
                    inventory.setItem(pair[1], first);
                }
                return new Applied(true, "tidy_master", drops);
            }
            case CORRUPTION_SWORD: {
                int start = random.nextInt(STORAGE_SLOTS);
                boolean soil = random.nextBoolean();
                Item replacementItem = soil ? Items.SOUL_SOIL : Items.SOUL_SAND;
                for (int offset = 0; offset < STORAGE_SLOTS; offset++) {
                    int index = (start + offset) % STORAGE_SLOTS;
                    ItemStack stack = inventory.getItem(index);
                    if (stack.isEmpty()) continue;
                    if (stack.getCount() == 1) {
                        inventory.setItem(index, new ItemStack(replacementItem, 1));
                        return new Applied(true, "corrupt", drops);
                    }
                    stack.shrink(1);
                    inventory.setItem(index, stack);
                    ItemStack replacement = new ItemStack(replacementItem, 1);
                    if (!inventory.add(replacement)) { drops.add(replacement.copy()); target.drop(replacement, false, Prediction.SERVER_ONLY); }
                    return new Applied(true, "corrupt", drops);
                }
                return new Applied(false, "noop_empty", drops);
            }
            case QILIN_BOW: {
                int start = random.nextInt(ARMORY_SLOTS);
                for (int offset = 0; offset < ARMORY_SLOTS; offset++) {
                    int index = (start + offset) % ARMORY_SLOTS;
                    ItemStack stack = inventory.getItem(index);
                    if (stack.isEmpty() || !PubbInterferenceTools.isQilinDisarmable(carrierId(stack))) continue;
                    inventory.setItem(index, ItemStack.EMPTY);
                    return new Applied(true, "qilin_disarm", drops);
                }
                return new Applied(false, "noop_empty", drops);
            }
            case DISARM_ROD: {
                ItemStack mainhand = inventory.getSelectedItem();
                ItemStack offhand = inventory.getItem(Inventory.SLOT_OFFHAND);
                boolean changed = !mainhand.isEmpty() || !offhand.isEmpty();
                inventory.setSelectedItem(ItemStack.EMPTY);
                inventory.setItem(Inventory.SLOT_OFFHAND, ItemStack.EMPTY);
                attacker.getInventory().setSelectedItem(ItemStack.EMPTY);
                return new Applied(changed, changed ? "disarm" : "noop_empty", drops);
            }
            default:
                throw new IllegalArgumentException("unknown tool " + tool);
        }
    }

    /** Legacy tag checks the vanilla item, so authored items are matched through their carrier. */
    private static String carrierId(ItemStack stack) {
        return String.valueOf(BuiltInRegistries.ITEM.getKey(stack.getItem()));
    }
}