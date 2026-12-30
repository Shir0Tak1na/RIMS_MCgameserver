package cn.rims.core.game;

import java.util.Optional;

public enum GameId {
    PUBB(1, "pubb", "PUBB 大逃杀"),
    BRIDGE(2, "bridge", "战桥"),
    COLORPARTY(3, "colorparty", "色盲派对"),
    SWON(4, "swon", "天弃之子"),
    FBO(5, "fbo", "FBO 击退"),
    DUEL(7, "duel", "1v1 单挑");

    private final int numericId;
    private final String key;
    private final String displayName;

    GameId(int numericId, String key, String displayName) {
        this.numericId = numericId;
        this.key = key;
        this.displayName = displayName;
    }

    public int numericId() {
        return numericId;
    }

    public String key() {
        return key;
    }

    public String displayName() {
        return displayName;
    }

    public static Optional<GameId> fromKey(String key) {
        if (key == null) return Optional.empty();
        for (GameId id : values()) {
            if (id.key.equalsIgnoreCase(key)) {
                return Optional.of(id);
            }
        }
        return Optional.empty();
    }

    public static Optional<GameId> fromNumericId(int numericId) {
        for (GameId id : values()) {
            if (id.numericId == numericId) {
                return Optional.of(id);
            }
        }
        return Optional.empty();
    }
}
