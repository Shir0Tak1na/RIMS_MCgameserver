package io.github.shir0tak1na.rims.services.loot;

import io.github.shir0tak1na.rims.api.runtime.DataValidationException;
import io.github.shir0tak1na.rims.api.runtime.LootCatalog;
import io.github.shir0tak1na.rims.api.runtime.LootPool;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Server-independent owner of the active loot catalogue.
 *
 * <p>Publication is all-or-nothing: authoring diagnostics from the {@link Source} and frozen
 * {@code LootCatalog.compile} rejections are collected into one report, and a rejected attempt never
 * touches the last good catalogue or advances the generation. The host touches Minecraft types not at
 * all, so it runs unchanged in a plain JVM test; the server thread rule is a caller obligation.
 */
public final class LootCatalogHost {
    /** Supplies a fresh authoring report for every reload; the host never caches file contents. */
    @FunctionalInterface
    public interface Source {
        LoadReport load();
    }

    /**
     * One authoring attempt: the candidate drafts, already formatted diagnostics, and the number of
     * files the source inspected for operator feedback.
     */
    public record LoadReport(List<LootPool> pools, List<String> diagnostics, int filesRead) {
        public LoadReport {
            pools = List.copyOf(pools);
            diagnostics = List.copyOf(diagnostics);
            if (filesRead < 0) throw new IllegalArgumentException("filesRead must be non-negative");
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
    private volatile LootCatalog active;
    private volatile long generation;

    public LootCatalogHost(Source source) {
        this.source = Objects.requireNonNull(source, "source");
    }

    /** Returns the last fully validated catalogue, or empty before the first successful publication. */
    public Optional<LootCatalog> current() {
        return Optional.ofNullable(active);
    }

    /** Identity of the active catalogue, or empty before the first successful publication. */
    public Optional<String> contentHash() {
        LootCatalog catalogue = active;
        return catalogue == null ? Optional.empty() : Optional.of(catalogue.contentHash());
    }

    /** Number of successful publications so far; 0 means nothing was ever published. */
    public long generation() {
        return generation;
    }

    /** Pool count of the active catalogue, or 0 before the first publication. */
    public int poolCount() {
        LootCatalog catalogue = active;
        return catalogue == null ? 0 : catalogue.poolCount();
    }

    /** Must be called on the server thread. A failed attempt is observational only and keeps the active catalogue. */
    public synchronized ReloadResult reload() {
        LoadReport report = source.load();
        List<String> diagnostics = new ArrayList<>(report.diagnostics());
        LootCatalog candidate = null;
        if (diagnostics.isEmpty()) {
            try {
                candidate = LootCatalog.compile(report.pools());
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
