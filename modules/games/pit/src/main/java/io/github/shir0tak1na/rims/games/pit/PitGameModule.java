package io.github.shir0tak1na.rims.games.pit;

import io.github.shir0tak1na.rims.api.RimsIdentity;

/** Module boundary marker. Gameplay ported from the legacy datapack belongs in this module. */
public final class PitGameModule {
    public static final String MODULE_ID = "rims-game-pit";
    public static final String LEGACY_NAMESPACE = "pit";
    public static final String CONTENT_PREFIX = RimsIdentity.NAMESPACE + ":" + LEGACY_NAMESPACE;
    private PitGameModule() {}
    public static String moduleId() { return MODULE_ID; }
}
