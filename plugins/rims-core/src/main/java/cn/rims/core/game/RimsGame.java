package cn.rims.core.game;

import cn.rims.core.plan.PlanContext;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;

/**
 * 统一接入 rims-core 开场计划与报名系统的玩法契约。
 * 对应数据包中的 <game>:plan/* 7 个钩子与互斥/探针接口。
 */
public interface RimsGame {

    GameId id();

    /**
     * 该玩法当前是否正在运行中（用于开场互斥检查）。
     */
    boolean isRunning();

    int minPlayers();

    int maxPlayers();

    /**
     * 是否仅允许生存/冒险模式玩家报名（战桥、色盲派对为 true）。
     */
    default boolean requiresSurvivalOrAdventure() {
        return false;
    }

    /**
     * 玩家此刻是否可以报名（例如对局中或清场中可返回拒绝原因，null 表示允许）。
     */
    default String checkJoinBlockedReason(Player player) {
        return null;
    }

    /**
     * 玩家主动执行玩法 join 入口时的扩展点，默认走统一 SignupManager。
     */
    default void onPlanAdmit(PlanContext ctx) {}

    default void onPlanBuild(PlanContext ctx) {}

    default void onPlanCountdownStart(PlanContext ctx) {}

    default void onPlanCountdownTick(PlanContext ctx) {}

    default void onPlanHold(PlanContext ctx) {}

    default void onPlanEnter(PlanContext ctx) {}

    default void onPlanAbort(PlanContext ctx, boolean silent) {}

    /**
     * 只读探针状态摘要。
     */
    default String probeSummary() {
        return id().displayName() + ": running=" + isRunning();
    }

    /**
     * 只读探针异常列表（空列表表示无异常）。
     */
    default List<String> probeAnomalies() {
        return Collections.emptyList();
    }
}
