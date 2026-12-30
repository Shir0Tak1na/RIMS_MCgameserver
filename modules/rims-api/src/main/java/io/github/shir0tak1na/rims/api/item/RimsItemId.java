package io.github.shir0tak1na.rims.api.item;

import java.util.Objects;
import java.util.Optional;
import java.util.regex.Pattern;

/** Stable RIMS item type id. This is a type declaration, never a proof of uniqueness or ownership. */
public record RimsItemId(String namespace, String path) {
    private static final int MAX_LENGTH = 256;
    private static final Pattern NAMESPACE = Pattern.compile("[a-z0-9_.-]+");
    private static final Pattern PATH = Pattern.compile("[a-z0-9_./-]+");

    public RimsItemId {
        Objects.requireNonNull(namespace, "namespace");
        Objects.requireNonNull(path, "path");
        if (!NAMESPACE.matcher(namespace).matches() || !PATH.matcher(path).matches()
                || namespace.length() + path.length() + 1 > MAX_LENGTH) {
            throw new IllegalArgumentException("invalid RIMS item id: " + namespace + ":" + path);
        }
    }

    public static Optional<RimsItemId> parse(String raw) {
        if (raw == null) return Optional.empty();
        int split = raw.indexOf(':');
        if (split <= 0 || split != raw.lastIndexOf(':')) return Optional.empty();
        try {
            return Optional.of(new RimsItemId(raw.substring(0, split), raw.substring(split + 1)));
        } catch (IllegalArgumentException invalid) {
            return Optional.empty();
        }
    }

    public String asString() {
        return namespace + ":" + path;
    }

    @Override
    public String toString() {
        return asString();
    }
}
