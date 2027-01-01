package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.api.loot.CountRange;
import io.github.shir0tak1na.rims.api.loot.LootModifier;
import io.github.shir0tak1na.rims.api.runtime.LootEntry;
import io.github.shir0tak1na.rims.api.runtime.LootPool;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Pure formatting of the {@code /rimsloot} diagnostics, split out so the operator-visible wording is
 * locked by a plain unit test instead of a Minecraft command invocation.
 *
 * <p>Every method returns complete chat lines including the {@code [RIMS] } prefix; the command sends
 * them verbatim. Wording is deliberately stable: operators grep it and tests pin it.
 */
final class RimsLootFormat {
    private static final String PREFIX = "[RIMS] ";

    private RimsLootFormat() {}

    /** One-line status of the active table. */
    static String listHeader(long generation, int poolCount, String contentHash) {
        return PREFIX + "Loot catalogue: generation " + generation + ", pools " + poolCount
                + ", hash " + contentHash;
    }

    /** One pool of {@code /rimsloot list}: id, entry count and the summary of its count ranges. */
    static String listPool(LootPool pool, List<CountRange> counts) {
        return PREFIX + "  " + pool.id() + " (" + entryCount(pool.entries().size()) + ", "
                + countSummary(counts) + ")";
    }

    /** Header line of {@code /rimsloot show <pool>}. */
    static String showHeader(LootPool pool, List<CountRange> counts) {
        return PREFIX + "pool " + pool.id() + " (" + entryCount(pool.entries().size()) + ", "
                + countSummary(counts) + ")";
    }

    /** One line per entry, in declaration order, with the resolved weight and count range. */
    static List<String> showEntries(LootPool pool, List<CountRange> counts) {
        return showEntries(pool, counts, List.of());
    }

    /**
     * One line per entry, in declaration order, with the resolved weight, count range and, when the entry
     * declares any, its draw-time modifiers.
     */
    static List<String> showEntries(LootPool pool, List<CountRange> counts,
            List<List<LootModifier>> modifiers) {
        List<LootEntry> entries = pool.entries();
        List<String> lines = new ArrayList<>(entries.size());
        for (int index = 0; index < entries.size(); index++) {
            LootEntry entry = entries.get(index);
            String kind;
            String id;
            if (entry instanceof LootEntry.ItemEntry item) {
                kind = "item";
                id = item.itemId();
            } else {
                kind = "pool";
                id = ((LootEntry.PoolReference) entry).poolId();
            }
            StringBuilder line = new StringBuilder(PREFIX).append("  ").append(index + 1).append(". ")
                    .append(kind).append(' ').append(id).append(" weight ").append(entry.weight())
                    .append(" count ").append(range(counts, index));
            List<LootModifier> declared = index < modifiers.size() ? modifiers.get(index) : List.of();
            if (!declared.isEmpty()) {
                line.append(" modifiers ");
                for (int modifierIndex = 0; modifierIndex < declared.size(); modifierIndex++) {
                    if (modifierIndex > 0) line.append(", ");
                    line.append(declared.get(modifierIndex).describe());
                }
            }
            lines.add(line.toString());
        }
        return Collections.unmodifiableList(lines);
    }

    /** One draw result line; the player chat copy and the server console/RCON copy are identical. */
    static String drawLine(int ordinal, String itemId, int count) {
        return PREFIX + "draw #" + ordinal + " -> " + itemId + " x" + count;
    }

    /**
     * Draw line including the modifiers that were actually applied, e.g.
     * {@code [RIMS] draw #1 -> minecraft:diamond_sword x1 [+minecraft:sharpness=3, damage=241]}.
     * An entry without modifiers prints exactly the plain {@link #drawLine(int, String, int)} line.
     */
    static String drawLine(int ordinal, String itemId, int count, List<String> modifiers) {
        String line = drawLine(ordinal, itemId, count);
        if (modifiers == null || modifiers.isEmpty()) return line;
        return line + " [+" + String.join(", ", modifiers) + "]";
    }

    /**
     * Draw line including both the modifiers that applied and the enchantment modifiers that changed
     * nothing, e.g. {@code [RIMS] draw #1 -> minecraft:diamond_pickaxe x1 [!enchant_randomly #rims:weapon
     * l1..1 -> no compatible member]}. Each skip carries its own reason, so an empty group, a group whose
     * members the item cannot take and a roll budget that ran out never read as the same failure.
     */
    static String drawLine(int ordinal, String itemId, int count, List<String> modifiers,
            List<LootModifierApplier.Skip> skips) {
        return drawLine(ordinal, itemId, count, modifiers) + skipSuffix(skips);
    }

    /**
     * The {@code [!modifier -> reason, ...]} tail of a draw line, or the empty string when the entry
     * had no skipped modifier.
     *
     * <p>Split out so the command can render the success part green and this tail red while the text
     * of the whole line stays exactly {@link #drawLine(int, String, int, List, List)}.</p>
     */
    static String skipSuffix(List<LootModifierApplier.Skip> skips) {
        if (skips == null || skips.isEmpty()) return "";
        StringBuilder suffix = new StringBuilder(" [!");
        for (int index = 0; index < skips.size(); index++) {
            if (index > 0) suffix.append(", ");
            LootModifierApplier.Skip skip = skips.get(index);
            suffix.append(skip.modifier()).append(" -> ").append(skip.outcome().label());
        }
        return suffix.append(']').toString();
    }

    /** Extra player-only line when the drawn stack did not fit and was dropped instead. */
    static String drawDroppedLine(String itemId, int count) {
        return PREFIX + "  inventory full; dropped " + itemId + " x" + count;
    }

    /** Failure line when the draw is refused because the draw call itself rejected the table. */
    static String drawFailedLine(int ordinal, String reason) {
        return PREFIX + "draw #" + ordinal + " failed: " + reason;
    }

    /**
     * Failure line when the active table has no single usable draw root: the draw pool is absent and the
     * root count is not exactly one. Every root id is listed so the operator can add the missing pool.
     */
    static String drawRootUnresolved(List<String> roots) {
        if (roots.isEmpty()) {
            return PREFIX + "Cannot draw: every declared pool is referenced by another pool.";
        }
        return PREFIX + "Cannot draw: declare a rims:pubb/draw pool, or keep exactly one root pool."
                + " Roots (" + roots.size() + "): " + String.join(", ", roots);
    }

    /** Failure line for a drawn item id that the vanilla registry does not know. */
    static String drawUnknownItem(String itemId) {
        return PREFIX + "Drawn item " + itemId + " is not a registered item; nothing was granted.";
    }

    /** Failure line for a pool id that the active table does not declare. */
    static String unknownPool(String poolId) {
        return PREFIX + "Unknown loot pool " + poolId + ". Use /rimsloot list to see the declared pool ids.";
    }

    /** Failure line when nothing was ever published. */
    static String noActiveTable() {
        return PREFIX + "No loot catalogue is active. Check the server log or ask an operator to run"
                + " /rimsloot reload.";
    }

    /**
     * Compact summary of a count vector: the single range when all entries agree, otherwise every
     * distinct range in order of first appearance, so a mixed pool is visible without opening the file.
     */
    static String countSummary(List<CountRange> counts) {
        if (counts.isEmpty()) return "count " + CountRange.exact(1);
        List<CountRange> distinct = new ArrayList<>();
        for (CountRange range : counts) {
            if (!distinct.contains(range)) distinct.add(range);
        }
        if (distinct.size() == 1) return "count " + distinct.getFirst();
        StringBuilder summary = new StringBuilder("counts ");
        for (int index = 0; index < distinct.size(); index++) {
            if (index > 0) summary.append(", ");
            summary.append(distinct.get(index));
        }
        return summary.toString();
    }

    private static CountRange range(List<CountRange> counts, int index) {
        return index < counts.size() ? counts.get(index) : CountRange.exact(1);
    }

    private static String entryCount(int entries) {
        return entries + (entries == 1 ? " entry" : " entries");
    }
}
