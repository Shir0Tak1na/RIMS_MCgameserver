package cn.rims.pubb;

import cn.rims.trace.RimsTracePlugin;
import cn.rims.trace.TraceSessionConfig;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.UUID;
import java.util.function.BiFunction;

final class PubbTraceBridge {
    private PubbTraceBridge() {}

    static boolean isAvailable() {
        return Bukkit.getPluginManager().isPluginEnabled("RIMSTrace");
    }

    static void beginSession(BiFunction<Player, ItemStack, String> weaponResolver) {
        if (!isAvailable()) return;
        Impl.beginSession(weaponResolver);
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
        static void beginSession(BiFunction<Player, ItemStack, String> weaponResolver) {
            RimsTracePlugin tp = RimsTracePlugin.get();
            if (tp != null) {
                tp.trace().configure(new TraceSessionConfig(weaponResolver, null, null, true));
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
