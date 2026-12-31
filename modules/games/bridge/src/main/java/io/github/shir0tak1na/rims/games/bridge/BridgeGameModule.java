package io.github.shir0tak1na.rims.games.bridge;

import io.github.shir0tak1na.rims.api.RimsIdentity;

/** Module boundary marker. Gameplay ported from the legacy datapack belongs in this module. */
public final class BridgeGameModule {
    public static final String MODULE_ID = "rims-game-bridge";
    public static final String LEGACY_NAMESPACE = "bridge";
    public static final String CONTENT_PREFIX = RimsIdentity.NAMESPACE + ":" + LEGACY_NAMESPACE;
    private BridgeGameModule() {}
    public static String moduleId() { return MODULE_ID; }
}
