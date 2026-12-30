package cn.rims.duel;

import cn.rims.trace.PlayerTraceStats;
import cn.rims.trace.RimsTracePlugin;
import cn.rims.trace.TraceSessionConfig;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.Locale;
import java.util.UUID;

final class DuelTraceBridge {
    private DuelTraceBridge() {}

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

    static void broadcastDuelReport(UUID a, String nameA, UUID b, String nameB) {
        if (!isAvailable() || a == null || b == null) return;
        Impl.broadcastDuelReport(a, nameA, b, nameB);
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

        static void broadcastDuelReport(UUID a, String nameA, UUID b, String nameB) {
            RimsTracePlugin tp = RimsTracePlugin.get();
            if (tp == null) return;
            PlayerTraceStats sA = tp.trace().stats(a).orElse(null);
            PlayerTraceStats sB = tp.trace().stats(b).orElse(null);
            if (sA != null && sB != null) {
                Bukkit.broadcast(Component.text(
                    String.format(Locale.ROOT, "[Duel 战报] %s：输出 %.1f / 回复 %.1f ｜ %s：输出 %.1f / 回复 %.1f",
                        nameA, sA.totalDealt(), sA.totalHealed(), nameB, sB.totalDealt(), sB.totalHealed()),
                    NamedTextColor.AQUA
                ));
            }
        }
    }
}
