package io.github.shir0tak1na.rims.spike.arena;
import java.util.Objects;
import java.util.regex.Pattern;
/** Unique arena allocation name, independent of its owner/instance id. */
public record ArenaId(String namespace, String path) {
    private static final Pattern NS = Pattern.compile("[a-z0-9_.-]+");
    private static final Pattern PATH = Pattern.compile("[a-z0-9_./-]+");
    public ArenaId {
        Objects.requireNonNull(namespace, "namespace"); Objects.requireNonNull(path, "path");
        if (!NS.matcher(namespace).matches() || !PATH.matcher(path).matches() || namespace.length() + path.length() + 1 > 256) throw new IllegalArgumentException("invalid arena id");
    }
    @Override public String toString() { return namespace + ":" + path; }
}
