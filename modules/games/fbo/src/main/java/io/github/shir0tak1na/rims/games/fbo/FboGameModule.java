package io.github.shir0tak1na.rims.games.fbo;

import io.github.shir0tak1na.rims.api.RimsIdentity;

/** Module boundary marker. Gameplay ported from the legacy datapack belongs in this module. */
public final class FboGameModule {
    public static final String MODULE_ID = "rims-game-fbo";
    public static final String LEGACY_NAMESPACE = "fbo";
    public static final String CONTENT_PREFIX = RimsIdentity.NAMESPACE + ":" + LEGACY_NAMESPACE;
    private FboGameModule() {}
    public static String moduleId() { return MODULE_ID; }
}
