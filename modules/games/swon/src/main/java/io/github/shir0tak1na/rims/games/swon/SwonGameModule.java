package io.github.shir0tak1na.rims.games.swon;

import io.github.shir0tak1na.rims.api.RimsIdentity;

/** Module boundary marker. Gameplay ported from the legacy datapack belongs in this module. */
public final class SwonGameModule {
    public static final String MODULE_ID = "rims-game-swon";
    public static final String LEGACY_NAMESPACE = "swon";
    public static final String CONTENT_PREFIX = RimsIdentity.NAMESPACE + ":" + LEGACY_NAMESPACE;
    private SwonGameModule() {}
    public static String moduleId() { return MODULE_ID; }
}
