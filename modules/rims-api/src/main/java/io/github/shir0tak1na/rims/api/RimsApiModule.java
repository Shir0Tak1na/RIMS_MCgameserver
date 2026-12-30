package io.github.shir0tak1na.rims.api;

/** M0 placement marker. Public runtime contracts are not frozen yet. */
public final class RimsApiModule {
    public static final String ID = "rims-api";

    private RimsApiModule() {
    }

    public static String moduleId() {
        return ID;
    }
}
