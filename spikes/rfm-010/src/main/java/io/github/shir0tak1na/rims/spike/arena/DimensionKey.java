package io.github.shir0tak1na.rims.spike.arena;
import java.util.Objects;
import java.util.regex.Pattern;
/** Stable dimension identifier; no live Minecraft objects cross this pure-Java boundary. */
public record DimensionKey(String namespace, String path) {
    private static final Pattern NS = Pattern.compile("[a-z0-9_.-]+");
    private static final Pattern PATH = Pattern.compile("[a-z0-9_./-]+");
    public DimensionKey {
        Objects.requireNonNull(namespace, "namespace"); Objects.requireNonNull(path, "path");
        if (!NS.matcher(namespace).matches() || !PATH.matcher(path).matches() || namespace.length() + path.length() + 1 > 256) throw new IllegalArgumentException("invalid dimension key");
    }
    public static DimensionKey parse(String raw) {
        Objects.requireNonNull(raw, "raw"); int i = raw.indexOf(':'); if (i <= 0 || i != raw.lastIndexOf(':')) throw new IllegalArgumentException("dimension must be namespace:path");
        return new DimensionKey(raw.substring(0, i), raw.substring(i + 1));
    }
    @Override public String toString() { return namespace + ":" + path; }
}
