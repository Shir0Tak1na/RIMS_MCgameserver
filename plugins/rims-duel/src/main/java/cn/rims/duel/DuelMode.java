package cn.rims.duel;

public enum DuelMode {
    CLASSIC("classic", "Classic · 经典铁套", false, false),
    SUMO("sumo", "Sumo · 空手相扑", true, false),
    BUILDUHC("builduhc", "BuildUHC · 钻套建战", false, true),
    ARCHER("archer", "Archer · 弓箭对决", false, false),
    CROSSBOW("crossbow", "Crossbow · 诸葛连弩", false, false);

    private final String key;
    private final String label;
    private final boolean sumoPool;
    private final boolean disableNaturalRegen;

    DuelMode(String key, String label, boolean sumoPool, boolean disableNaturalRegen) {
        this.key = key;
        this.label = label;
        this.sumoPool = sumoPool;
        this.disableNaturalRegen = disableNaturalRegen;
    }

    public String key() {
        return key;
    }

    public String label() {
        return label;
    }

    public boolean isSumoPool() {
        return sumoPool;
    }

    public boolean disableNaturalRegen() {
        return disableNaturalRegen;
    }
}
