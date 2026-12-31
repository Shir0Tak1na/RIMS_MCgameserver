package io.github.shir0tak1na.rims.games.opencase;

import io.github.shir0tak1na.rims.api.RimsIdentity;

/** Module boundary marker. Gameplay ported from the legacy datapack belongs in this module. */
public final class OpenCaseGameModule {
    public static final String MODULE_ID = "rims-game-opencase";
    public static final String LEGACY_NAMESPACE = "opencase";
    public static final String CONTENT_PREFIX = RimsIdentity.NAMESPACE + ":" + LEGACY_NAMESPACE;
    private OpenCaseGameModule() {}
    public static String moduleId() { return MODULE_ID; }
}
