package io.github.shir0tak1na.rims.persistence;

/** M0 placement marker. Persistence backends are deliberately undecided. */
public final class RimsPersistenceModule {
    public static final String ID = "rims-persistence";

    private RimsPersistenceModule() {
    }

    public static String moduleId() {
        return ID;
    }
}
