package cn.rims.trace;

import com.mojang.brigadier.Command;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;

public final class RimsTracePlugin extends JavaPlugin {
    private static RimsTracePlugin instance;
    private TraceManager traceManager;

    public static RimsTracePlugin get() {
        return instance;
    }

    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        this.traceManager = new TraceManager(this);
        Bukkit.getPluginManager().registerEvents(traceManager, this);

        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
            event.registrar().register(
                Commands.literal("trace")
                    .then(Commands.literal("panel")
                        .executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) {
                                traceManager.showPersonalPanel(p);
                            }
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("last")
                        .executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) {
                                traceManager.showLastDamagePanel(p);
                            }
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("probe")
                        .requires(src -> src.getSender().hasPermission("rims.admin"))
                        .executes(ctx -> {
                            ctx.getSource().getSender().sendMessage(Component.text(
                                "[RIMSTrace] 当前追踪玩家数：" + traceManager.trackedCount(),
                                NamedTextColor.AQUA
                            ));
                            return Command.SINGLE_SUCCESS;
                        }))
                    .build(),
                "R.I.M.S. Damage Trace commands"
            )
        );

        getLogger().info("RIMSTrace v" + getPluginMeta().getVersion() + " enabled.");
    }

    @Override
    public void onDisable() {
        if (traceManager != null) {
            traceManager.clearAll();
        }
        instance = null;
    }

    public TraceManager trace() {
        return traceManager;
    }
}
