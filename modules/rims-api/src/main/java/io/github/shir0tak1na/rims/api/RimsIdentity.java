package io.github.shir0tak1na.rims.api;

import java.util.Objects;
import java.util.regex.Pattern;

/** Stable product identity shared by RIMS runtime modules. */
public final class RimsIdentity {
    public static final String MOD_ID = "rims";
    public static final String NAMESPACE = "rims";
    private static final Pattern PATH = Pattern.compile("[a-z0-9_.-]+(/[a-z0-9_.-]+)*");

    private RimsIdentity() {
    }

    /** Returns a namespaced RIMS identifier, rejecting malformed or unqualified paths. */
    public static String id(String path) {
        Objects.requireNonNull(path, "path");
        if (!PATH.matcher(path).matches()) {
            throw new IllegalArgumentException("Invalid RIMS identifier path: " + path);
        }
        return NAMESPACE + ":" + path;
    }
}
