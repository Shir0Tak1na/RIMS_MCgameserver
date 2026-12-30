package io.github.shir0tak1na.rims.api.runtime;

import java.util.Objects;

/**
 * Thread-safe publication boundary for atomic config+loot bundles.
 *
 * <p>A successful {@link #install} constructs a new publication and generation;
 * it never mutates a previously returned {@link Publication} or
 * {@link PinnedDefinitions}. {@link #pinForNewInstance()} reads the active
 * publication exactly once, so one new instance receives one coherent generation
 * and bundle. Thread safety here does not schedule reloads: the future Core must
 * invoke publication on its controlled reload path and create instances after
 * the reload it intends them to observe.
 */
public final class DefinitionRegistry {
    private long nextGeneration;
    private volatile Publication active;

    /**
     * Validates and publishes definitions for future pins only.
     *
     * <p>Validation and bundle construction happen before any state changes. A
     * failed call therefore leaves the active publication and generation intact.
     *
     * @param label non-null, non-blank diagnostic label of at most 128 UTF-16 code units
     * @param config immutable configuration snapshot
     * @param loot immutable loot catalog
     * @return the newly published generation/bundle pair
     * @throws NullPointerException if an argument is null
     * @throws IllegalArgumentException if the label is blank, malformed or too long
     */
    public synchronized Publication install(String label, ConfigSnapshot config, LootCatalog loot) {
        requireValidLabel(label);
        DefinitionBundle bundle = DefinitionBundle.compose(config, loot);
        long generation = nextGeneration + 1;
        if (generation <= 0) {
            throw new IllegalStateException("definition publication generation exhausted");
        }
        Publication publication = new Publication(generation, label, bundle);
        nextGeneration = generation;
        active = publication;
        return publication;
    }

    /**
     * Returns the currently active publication.
     *
     * @throws IllegalStateException if no definitions have been installed
     */
    public Publication current() {
        Publication snapshot = active;
        if (snapshot == null) {
            throw new IllegalStateException("No definitions have been installed");
        }
        return snapshot;
    }

    /**
     * Atomically pins the current generation and its immutable bundle for a new instance.
     * Later installs cannot change the returned object.
     *
     * @throws IllegalStateException if no definitions have been installed
     */
    public PinnedDefinitions pinForNewInstance() {
        Publication snapshot = current();
        return new PinnedDefinitions(snapshot.generation(), snapshot.label(), snapshot.bundle());
    }

    private static void requireValidLabel(String label) {
        if (label == null) {
            throw new NullPointerException("label");
        }
        if (label.isBlank() || label.length() > 128 || !TextChecks.isWellFormed(label)) {
            throw new IllegalArgumentException("label must be nonblank, well-formed and at most 128 characters");
        }
    }

    /** One successful immutable publication. Instances are created only by the registry. */
    public static final class Publication {
        private final long generation;
        private final String label;
        private final DefinitionBundle bundle;

        private Publication(long generation, String label, DefinitionBundle bundle) {
            if (generation <= 0) {
                throw new IllegalArgumentException("generation must be positive");
            }
            this.generation = generation;
            this.label = Objects.requireNonNull(label, "label");
            this.bundle = Objects.requireNonNull(bundle, "bundle");
        }

        /** Monotonic, one-based registry-local publication number. */
        public long generation() {
            return generation;
        }

        /** Verbatim diagnostic label supplied to {@link DefinitionRegistry#install}. */
        public String label() {
            return label;
        }

        /** The immutable config+loot pair published at this generation. */
        public DefinitionBundle bundle() {
            return bundle;
        }
    }

    /** Immutable per-instance pin captured from one active publication. */
    public static final class PinnedDefinitions {
        private final long generation;
        private final String label;
        private final DefinitionBundle bundle;

        private PinnedDefinitions(long generation, String label, DefinitionBundle bundle) {
            this.generation = generation;
            this.label = Objects.requireNonNull(label, "label");
            this.bundle = Objects.requireNonNull(bundle, "bundle");
        }

        /** Publication generation from which this pin was taken. */
        public long generation() {
            return generation;
        }

        /** Diagnostic label of the pinned publication, copied from {@link DefinitionRegistry#install}. */
        public String label() {
            return label;
        }

        /** Immutable config+loot pair this instance must keep using. */
        public DefinitionBundle bundle() {
            return bundle;
        }
    }
}
