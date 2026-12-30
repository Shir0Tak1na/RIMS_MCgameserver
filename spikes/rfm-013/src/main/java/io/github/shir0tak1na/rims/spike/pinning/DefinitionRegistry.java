package io.github.shir0tak1na.rims.spike.pinning;

import java.util.Objects;

/** Thread-safe publication boundary: instances pin one immutable bundle at creation. */
public final class DefinitionRegistry {
    private long nextGeneration;
    private volatile Published active;

    /** Replaces definitions for future instances only; never mutates old pins. */
    public synchronized Published install(String label, ConfigSnapshot config, LootCatalog loot) {
        if (label == null || label.isBlank() || label.length() > 128) {
            throw new IllegalArgumentException("label must be nonblank and at most 128 characters");
        }
        nextGeneration++;
        Published publication = new Published(nextGeneration, label, DefinitionBundle.compose(config, loot));
        active = publication;
        return publication;
    }

    /** Returns the current installed publication or fails if bootstrap never installed one. */
    public Published current() {
        Published snapshot = active;
        if (snapshot == null) {
            throw new IllegalStateException("No definitions have been installed");
        }
        return snapshot;
    }

    /** Pins exactly one generation/bundle pair for a newly created instance. */
    public PinnedDefinitions pinForNewInstance() {
        Published snapshot = current();
        return new PinnedDefinitions(snapshot.generation(), snapshot.label(), snapshot.bundle());
    }

    public record Published(long generation, String label, DefinitionBundle bundle) {
        public Published {
            Objects.requireNonNull(label, "label");
            Objects.requireNonNull(bundle, "bundle");
        }
    }

    public record PinnedDefinitions(long generation, String label, DefinitionBundle bundle) {
        public PinnedDefinitions {
            Objects.requireNonNull(label, "label");
            Objects.requireNonNull(bundle, "bundle");
        }
    }
}
