package io.github.shir0tak1na.rims.games.pubb;

import io.github.shir0tak1na.rims.api.RimsIdentity;

/** Module boundary marker. Gameplay ported from the legacy datapack belongs in this module. */
public final class PubbGameModule {
    public static final String MODULE_ID = "rims-game-pubb";
    public static final String LEGACY_NAMESPACE = "pubb";
    public static final String CONTENT_PREFIX = RimsIdentity.NAMESPACE + ":" + LEGACY_NAMESPACE;
    private PubbGameModule() {}
    public static String moduleId() { return MODULE_ID; }
}
