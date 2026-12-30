package cn.rims.core.game;

import java.util.Collection;
import java.util.Collections;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;

public final class GameRegistry {
    private final Map<GameId, RimsGame> games = new EnumMap<>(GameId.class);

    public void register(RimsGame game) {
        games.put(game.id(), game);
    }

    public void unregister(GameId id) {
        games.remove(id);
    }

    public Optional<RimsGame> get(GameId id) {
        return Optional.ofNullable(games.get(id));
    }

    public Optional<RimsGame> getByKey(String key) {
        return GameId.fromKey(key).flatMap(this::get);
    }

    public Collection<RimsGame> all() {
        return Collections.unmodifiableCollection(games.values());
    }

    /**
     * 检查是否有其他玩法正在运行。
     * @param ignoreGame 如果 force=true，可忽略自身玩法
     */
    public Optional<RimsGame> findRunningGame(GameId ignoreGame) {
        for (RimsGame game : games.values()) {
            if (ignoreGame != null && game.id() == ignoreGame) {
                continue;
            }
            if (game.isRunning()) {
                return Optional.of(game);
            }
        }
        return Optional.empty();
    }
}
