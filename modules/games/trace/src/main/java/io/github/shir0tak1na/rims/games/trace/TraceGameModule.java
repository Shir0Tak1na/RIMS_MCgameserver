package io.github.shir0tak1na.rims.games.trace;

import io.github.shir0tak1na.rims.api.RimsIdentity;

/** Module boundary marker. Gameplay ported from the legacy datapack belongs in this module. */
public final class TraceGameModule {
    public static final String MODULE_ID = "rims-game-trace";
    public static final String LEGACY_NAMESPACE = "trace";
    public static final String CONTENT_PREFIX = RimsIdentity.NAMESPACE + ":" + LEGACY_NAMESPACE;
    private TraceGameModule() {}
    public static String moduleId() { return MODULE_ID; }
}
