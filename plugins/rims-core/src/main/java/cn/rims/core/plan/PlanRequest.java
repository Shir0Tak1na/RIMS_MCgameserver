package cn.rims.core.plan;

import cn.rims.core.game.GameId;

public record PlanRequest(
    GameId gameId,
    PlanMode mode,
    boolean parallel,
    int ticks,
    int holdMax,
    boolean force
) {
    public static PlanRequest signup(GameId gameId, boolean parallel, int ticks, int holdMax) {
        return new PlanRequest(gameId, PlanMode.SIGNUP, parallel, ticks, holdMax, false);
    }

    public static PlanRequest direct(GameId gameId, boolean parallel, int ticks, int holdMax, boolean force) {
        return new PlanRequest(gameId, PlanMode.DIRECT, parallel, ticks, holdMax, force);
    }
}
