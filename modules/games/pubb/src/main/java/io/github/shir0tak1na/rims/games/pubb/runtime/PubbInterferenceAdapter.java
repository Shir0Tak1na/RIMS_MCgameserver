package io.github.shir0tak1na.rims.games.pubb.runtime;

import io.github.shir0tak1na.rims.games.pubb.items.PubbInterferenceRules.Tool;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.random.RandomGenerator;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.util.Prediction;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Fabric/server-thread adapter applying PUBB interference tools to real online player inventories after a valid hit. */
public final class PubbInterferenceAdapter {
    private static final Logger LOGGER = LoggerFactory.getLogger("rims-pubb");
    @FunctionalInterface public interface ToolResolver { Optional<Tool> resolve(ItemStack attackerMainhand); }
    public record Applied(boolean changed, String effect, List<ItemStack> drops) { public Applied { drops = List.copyOf(drops); } }
    private PubbInterferenceAdapter() {}
    /** Must be called once during server mod initialization; event callbacks execute on the server thread. */
    public static void install(ToolResolver resolver) {
        ServerLivingEntityEvents.AFTER_DAMAGE.register((victim, source, baseDamage, damageTaken, blocked) -> onAfterDamage(resolver, victim, source, damageTaken, blocked));
        LOGGER.info("PUBB interference adapter installed: pollution/erosion/tidy/corruption active");
    }
    static void onAfterDamage(ToolResolver resolver, LivingEntity victim, DamageSource source, float damageTaken, boolean blocked) {
        if (blocked || damageTaken <= 0f || !(victim instanceof ServerPlayer target)) return;
        if (!(source.getEntity() instanceof ServerPlayer attacker) || attacker == target) return;
        Optional<Tool> tool = resolver.resolve(attacker.getMainHandItem()); if (tool.isEmpty()) return;
        if (!(target.getInventory() instanceof Inventory)) return;
        Applied result = apply(tool.get(), target, java.util.concurrent.ThreadLocalRandom.current());
        if (result.changed()) LOGGER.info("PUBB interference tool={} attacker={} target={} effect={} drops={}", tool.get(), attacker.getScoreboardName(), target.getScoreboardName(), result.effect(), result.drops().size());
    }
    /** Applies tool to the real 36-slot player inventory; leftover full-inventory rewards are dropped as item entities. */
    public static Applied apply(Tool tool, ServerPlayer target, RandomGenerator random) {
        Inventory inv = target.getInventory(); int slots = inv.getContainerSize(); List<ItemStack> drops = new ArrayList<>();
        switch (tool) {
            case POLLUTION_SWORD: { ItemStack pane = new ItemStack(Items.STAINED_GLASS_PANE.gray(), 1); if (!inv.add(pane)) { drops.add(pane.copy()); target.drop(pane, false, Prediction.SERVER_ONLY); } return new Applied(true, "pollute", drops); }
            case EROSION_SWORD: { int start = random.nextInt(slots); for (int off = 0; off < slots; off++) { int i = (start + off) % slots; ItemStack stack = inv.getItem(i); if (stack.isEmpty()) continue; stack.shrink(1); if (stack.isEmpty()) inv.setItem(i, ItemStack.EMPTY); else inv.setItem(i, stack); return new Applied(true, "erode", drops); } return new Applied(false, "noop_empty", drops); }
            case TIDY_MASTER: { List<Integer> order = new ArrayList<>(); for (int i = 0; i < slots; i++) order.add(i); for (int i = slots - 1; i > 0; i--) { int j = random.nextInt(i + 1); int tmp = order.get(i); order.set(i, order.get(j)); order.set(j, tmp); } List<ItemStack> before = new ArrayList<>(); for (int i = 0; i < slots; i++) before.add(inv.getItem(i).copy()); for (int i = 0; i < slots; i += 2) { int a = order.get(i), b = order.get(i + 1); inv.setItem(a, before.get(b)); inv.setItem(b, before.get(a)); } return new Applied(true, "tidy_master", drops); }
            case CORRUPTION_SWORD: { int start = random.nextInt(slots); boolean soil = random.nextBoolean(); Item replacementItem = soil ? Items.SOUL_SOIL : Items.SOUL_SAND; for (int off = 0; off < slots; off++) { int i = (start + off) % slots; ItemStack stack = inv.getItem(i); if (stack.isEmpty()) continue; if (stack.getCount() == 1) { inv.setItem(i, new ItemStack(replacementItem, 1)); return new Applied(true, "corrupt", drops); } stack.shrink(1); inv.setItem(i, stack); ItemStack replacement = new ItemStack(replacementItem, 1); if (!inv.add(replacement)) { drops.add(replacement.copy()); target.drop(replacement, false, Prediction.SERVER_ONLY); } return new Applied(true, "corrupt", drops); } return new Applied(false, "noop_empty", drops); }
            default: throw new IllegalArgumentException("unknown tool " + tool);
        }
    }
}