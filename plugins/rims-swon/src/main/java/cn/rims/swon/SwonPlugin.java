package cn.rims.swon;

import cn.rims.core.RimsCorePlugin;
import cn.rims.core.game.GameId;
import com.mojang.brigadier.Command;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

public final class SwonPlugin extends JavaPlugin {
    private SwonGame game;
    private BukkitTask tickTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        RimsCorePlugin core = RimsCorePlugin.get();
        this.game = new SwonGame(this, core);
        core.games().register(game);
        core.reloads().register("RIMSSwon", this::reloadConfig);
        core.placeholders().register("swon_state", p -> game.stateLabel());
        core.placeholders().register("swon_stage", p -> String.valueOf(game.stageNumber()));
        core.placeholders().register("swon_alive", p -> String.valueOf(game.aliveCount()));
        core.placeholders().register("swon_timer", p -> game.remainingSeconds() + "s");
        core.placeholders().register("swon_disasters", p -> String.valueOf(game.activeDisasterCount()));
        Bukkit.getPluginManager().registerEvents(game, this);
        this.tickTask = Bukkit.getScheduler().runTaskTimer(this, game::tick, 1L, 1L);

        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            var debugDisaster = Commands.literal("disaster");
            for (SwonDisasterType type : SwonDisasterType.values()) {
                debugDisaster.then(Commands.literal(type.name().toLowerCase())
                    .executes(ctx -> {
                        game.triggerDebugDisaster(type, 1);
                        return Command.SINGLE_SUCCESS;
                    }));
            }

            event.registrar().register(
                Commands.literal("swon")
                    .then(Commands.literal("lobby")
                        .requires(src -> src.getSender().hasPermission("rims.admin"))
                        .executes(ctx -> {
                            game.startLobby();
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("start")
                        .requires(src -> src.getSender().hasPermission("rims.admin"))
                        .executes(ctx -> {
                            game.startImmediate();
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("join")
                        .executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) {
                                core.signup().join(p, GameId.SWON);
                            }
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("leave")
                        .executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) {
                                core.signup().leaveGame(p, GameId.SWON);
                            }
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("stop")
                        .requires(src -> src.getSender().hasPermission("rims.admin"))
                        .executes(ctx -> {
                            game.stopGame(false);
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("status")
                        .executes(ctx -> {
                            ctx.getSource().getSender().sendMessage(Component.text("[天弃之子] " + game.probeSummary(), NamedTextColor.AQUA));
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("debug")
                        .requires(src -> src.getSender().hasPermission("rims.admin"))
                        .then(debugDisaster))
                    .build(),
                "R.I.M.S. SWON (天弃之子) commands"
            );
        });

        getLogger().info("RIMSSwon v" + getPluginMeta().getVersion() + " enabled (40 disasters loaded).");
    }

    @Override
    public void onDisable() {
        if (tickTask != null) {
            tickTask.cancel();
            tickTask = null;
        }
        if (game != null) {
            game.stopGame(true);
            RimsCorePlugin core = RimsCorePlugin.get();
            core.games().unregister(GameId.SWON);
            core.reloads().unregister("RIMSSwon");
        }
    }
}
