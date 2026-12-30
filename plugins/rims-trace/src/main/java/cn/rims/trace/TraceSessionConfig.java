package cn.rims.trace;

import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.function.BiConsumer;
import java.util.function.BiFunction;

/**
 * 玩法接入 rims-trace 的可选定制钩子（对应 trace:data cfg）。
 */
public record TraceSessionConfig(
    BiFunction<Player, ItemStack, String> weaponNameProvider,
    BiConsumer<Player, Double> floatingDamageHandler,
    BiConsumer<Player, DamageRecord> killSummaryHandler,
    boolean broadcastKillSummary
) {
    public static TraceSessionConfig defaults() {
        return new TraceSessionConfig(null, null, null, true);
    }
}
