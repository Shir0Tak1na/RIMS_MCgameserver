package cn.rims.core.ui;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.scoreboard.Scoreboard;

import java.util.ArrayList;
import java.util.List;

/**
 * 栈式侧栏所有权服务（对应 rims:ui/sidebar）。
 * 支持多玩法有序申请/释放侧栏，退出时自动恢复上一层侧栏。
 */
public final class SidebarService {
    private record Entry(String owner, Scoreboard scoreboard) {}

    private final List<Entry> stack = new ArrayList<>();

    public void acquire(String owner, Scoreboard scoreboard) {
        stack.removeIf(e -> e.owner().equals(owner));
        stack.add(new Entry(owner, scoreboard));
        sync();
    }

    public void release(String owner) {
        boolean removed = stack.removeIf(e -> e.owner().equals(owner));
        if (removed) {
            sync();
        }
    }

    public void sync() {
        Scoreboard target = stack.isEmpty()
            ? Bukkit.getScoreboardManager().getMainScoreboard()
            : stack.getLast().scoreboard();
        for (Player player : Bukkit.getOnlinePlayers()) {
            player.setScoreboard(target);
        }
    }

    public void applyTo(Player player) {
        if (stack.isEmpty()) {
            return;
        }
        player.setScoreboard(stack.getLast().scoreboard());
    }
}
