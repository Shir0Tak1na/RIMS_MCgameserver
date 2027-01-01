package io.github.shir0tak1na.rims.services.loot;

import io.github.shir0tak1na.rims.api.loot.CountRange;
import io.github.shir0tak1na.rims.api.loot.LootModifier;
import io.github.shir0tak1na.rims.api.loot.LootTable;
import io.github.shir0tak1na.rims.api.runtime.DataValidationException;
import io.github.shir0tak1na.rims.api.runtime.LootCatalog;
import io.github.shir0tak1na.rims.api.runtime.LootPool;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Server-independent owner of the active loot table.
 *
 * <p>Publication is all-or-nothing: authoring diagnostics from the {@link Source}, frozen
 * {@code LootCatalog.compile} rejections and the v2 count checks of {@link LootTable#compile} are
 * collected into one report, and a rejected attempt never touches the last good table or advances the
 * generation. The host touches Minecraft types not at all, so it runs unchanged in a plain JVM test;
 * the server thread rule is a caller obligation.
 */
public final class LootCatalogHost {
    /** Supplies a fresh authoring report for every reload; the host never caches file contents. */
    @FunctionalInterface
    public interface Source {
        LoadReport load();
    }

    /**
     * One authoring attempt: the candidate drafts, their stack-size ranges, their per-entry modifier
     * lists, the already formatted diagnostics, and the number of files the source inspected for
     * operator feedback.
     */
    public record LoadReport(List<LootPool> pools, Map<String, List<CountRange>> counts,
                             Map<String, List<List<LootModifier>>> modifiers, List<String> diagnostics,
                             int filesRead) {
        public LoadReport {
            pools = List.copyOf(pools);
            LinkedHashMap<String, List<CountRange>> countCopy = new LinkedHashMap<>();
            for (Map.Entry<String, List<CountRange>> member : counts.entrySet()) {
                countCopy.put(member.getKey(), List.copyOf(member.getValue()));
            }
            counts = Collections.unmodifiableMap(countCopy);
            LinkedHashMap<String, List<List<LootModifier>>> modifierCopy = new LinkedHashMap<>();
            for (Map.Entry<String, List<List<LootModifier>>> member : modifiers.entrySet()) {
                List<List<LootModifier>> perEntry = new ArrayList<>(member.getValue().size());
                for (List<LootModifier> entryModifiers : member.getValue()) {
                    perEntry.add(List.copyOf(entryModifiers));
                }
                modifierCopy.put(member.getKey(), List.copyOf(perEntry));
            }
            modifiers = Collections.unmodifiableMap(modifierCopy);
            diagnostics = List.copyOf(diagnostics);
            if (filesRead < 0) throw new IllegalArgumentException("filesRead must be non-negative");
        }

        /** A report with counts but no modifiers, e.g. from a caller that only authored stack sizes. */
        public LoadReport(List<LootPool> pools, Map<String, List<CountRange>> counts,
                          List<String> diagnostics, int filesRead) {
            this(pools, counts, Map.of(), diagnostics, filesRead);
        }

        /** A report whose pools all use the default {@code [1,1]} counts, i.e. a plain weighted pool set. */
        public LoadReport(List<LootPool> pools, List<String> diagnostics, int filesRead) {
            this(pools, Map.of(), Map.of(), diagnostics, filesRead);
        }
    }

    /** Immutable outcome of one reload attempt; {@code contentHash} is empty before the first publication. */
    public record ReloadResult(boolean accepted, long activeGeneration, int activePools, String contentHash,
                               int filesRead, List<String> diagnostics) {
        public ReloadResult {
            diagnostics = List.copyOf(diagnostics);
        }
    }

    private final Source source;
    private volatile LootTable active;
    private volatile long generation;

    public LootCatalogHost(Source source) {
        this.source = Objects.requireNonNull(source, "source");
    }

    /** Returns the last fully validated table, or empty before the first successful publication. */
    public Optional<LootTable> current() {
        return Optional.ofNullable(active);
    }

    /** Identity of the active table (catalog + counts), or empty before the first successful publication. */
    public Optional<String> contentHash() {
        LootTable table = active;
        return table == null ? Optional.empty() : Optional.of(table.contentHash());
    }

    /** Number of successful publications so far; 0 means nothing was ever published. */
    public long generation() {
        return generation;
    }

    /** Pool count of the active table, or 0 before the first publication. */
    public int poolCount() {
        LootTable table = active;
        return table == null ? 0 : table.poolCount();
    }

    /** Must be called on the server thread. A failed attempt is observational only and keeps the active table. */
    public synchronized ReloadResult reload() {
        LoadReport report = source.load();
        List<String> diagnostics = new ArrayList<>(report.diagnostics());
        LootTable candidate = null;
        if (diagnostics.isEmpty()) {
            try {
                LootCatalog catalogue = LootCatalog.compile(report.pools());
                candidate = LootTable.compile(catalogue, report.counts(), report.modifiers());
            } catch (DataValidationException rejected) {
                diagnostics.add("<runtime> [" + rejected.code() + "] " + rejected.path() + ": " + rejected.getMessage());
            }
        }
        if (candidate == null) {
            return new ReloadResult(false, generation, poolCount(), contentHash().orElse(""), report.filesRead(),
                    diagnostics);
        }
        active = candidate;
        generation++;
        return new ReloadResult(true, generation, candidate.poolCount(), candidate.contentHash(), report.filesRead(),
                diagnostics);
    }
}
