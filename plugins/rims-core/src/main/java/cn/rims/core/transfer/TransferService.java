package cn.rims.core.transfer;

import org.bukkit.entity.Player;

import java.util.function.Consumer;

/**
 * 跨玩法转场钩子（对应 rims:transfer/leave_pit）。
 * rims-pit 启动时注册自身退坑回调；其他玩法入场前统一调用 leavePitIfNeeded，无需硬依赖 rims-pit。
 */
public final class TransferService {
    private Consumer<Player> pitLeaveHandler;

    public void registerPitLeaveHandler(Consumer<Player> handler) {
        this.pitLeaveHandler = handler;
    }

    public void unregisterPitLeaveHandler() {
        this.pitLeaveHandler = null;
    }

    public void leavePitIfNeeded(Player player) {
        if (pitLeaveHandler != null && player != null) {
            try {
                pitLeaveHandler.accept(player);
            } catch (Throwable ignored) {}
        }
    }
}
