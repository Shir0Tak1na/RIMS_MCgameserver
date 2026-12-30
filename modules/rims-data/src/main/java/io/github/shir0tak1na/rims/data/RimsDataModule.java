package io.github.shir0tak1na.rims.data;

/** M0 placement marker. Legacy game data is not migrated in this milestone. */
public final class RimsDataModule {
    public static final String ID = "rims-data";

    private RimsDataModule() {
    }

    public static String moduleId() {
        return ID;
    }
}
