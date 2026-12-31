package io.github.shir0tak1na.rims.games.colorparty;

import io.github.shir0tak1na.rims.api.RimsIdentity;

/** Module boundary marker. Gameplay ported from the legacy datapack belongs in this module. */
public final class ColorPartyGameModule {
    public static final String MODULE_ID = "rims-game-colorparty";
    public static final String LEGACY_NAMESPACE = "colorparty";
    public static final String CONTENT_PREFIX = RimsIdentity.NAMESPACE + ":" + LEGACY_NAMESPACE;
    private ColorPartyGameModule() {}
    public static String moduleId() { return MODULE_ID; }
}
