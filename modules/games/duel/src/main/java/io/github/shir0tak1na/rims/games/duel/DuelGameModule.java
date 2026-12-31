package io.github.shir0tak1na.rims.games.duel;

import io.github.shir0tak1na.rims.api.RimsIdentity;

/** Module boundary marker. Gameplay ported from the legacy datapack belongs in this module. */
public final class DuelGameModule {
    public static final String MODULE_ID = "rims-game-duel";
    public static final String LEGACY_NAMESPACE = "duel";
    public static final String CONTENT_PREFIX = RimsIdentity.NAMESPACE + ":" + LEGACY_NAMESPACE;
    private DuelGameModule() {}
    public static String moduleId() { return MODULE_ID; }
}
