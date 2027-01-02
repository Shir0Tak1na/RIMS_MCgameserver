package cn.rims.swon;

import cn.rims.trace.RimsTracePlugin;
import cn.rims.trace.TraceSessionConfig;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.UUID;

final class SwonTraceBridge {
    private SwonTraceBridge() {}

    static boolean isAvailable() {
        return Bukkit.getPluginManager().isPluginEnabled("RIMSTrace");
    }

    static void beginSession() {
        if (!isAvailable()) return;
        Impl.beginSession();
    }

    static void enablePlayer(Player p) {
        if (!isAvailable()) return;
        Impl.enablePlayer(p);
    }

    static void disablePlayer(UUID id) {
        if (!isAvailable()) return;
        Impl.disablePlayer(id);
    }

    static void broadcastLeaderboard() {
        if (!isAvailable()) return;
        Impl.broadcastLeaderboard();
    }

    private static final class Impl {
        static void beginSession() {
            RimsTracePlugin tp = RimsTracePlugin.get();
            if (tp != null) {
                tp.trace().configure(new TraceSessionConfig(null, null, null, false));
                tp.trace().resetAll();
            }
        }

        static void enablePlayer(Player p) {
            RimsTracePlugin tp = RimsTracePlugin.get();
            if (tp != null) tp.trace().enablePlayer(p);
        }

        static void disablePlayer(UUID id) {
            RimsTracePlugin tp = RimsTracePlugin.get();
            if (tp != null) tp.trace().disablePlayer(id);
        }

        static void broadcastLeaderboard() {
            RimsTracePlugin tp = RimsTracePlugin.get();
            if (tp != null) tp.trace().broadcastLeaderboard();
        }
    }
}
