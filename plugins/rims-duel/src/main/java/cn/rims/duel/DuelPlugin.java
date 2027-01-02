package cn.rims.duel;

import cn.rims.core.RimsCorePlugin;
import cn.rims.core.game.GameId;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

public final class DuelPlugin extends JavaPlugin {
    private DuelGame game;
    private DuelModeGui modeGui;
    private BukkitTask tickTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        RimsCorePlugin core = RimsCorePlugin.get();
        this.game = new DuelGame(this, core);
        this.modeGui = new DuelModeGui(this, core, game);
        core.games().register(game);
        core.reloads().register("RIMSDuel", this::reloadConfig);
        core.placeholders().register("duel_state", p -> game.stateLabel());
        core.placeholders().register("duel_mode", p -> game.modeLabel());
        core.placeholders().register("duel_map", p -> game.mapLabel());
        core.placeholders().register("duel_time", p -> game.fightSeconds() + "s");
        core.placeholders().register("duel_opponent", game::opponentOf);
        Bukkit.getPluginManager().registerEvents(game, this);
        Bukkit.getPluginManager().registerEvents(modeGui, this);
        this.tickTask = Bukkit.getScheduler().runTaskTimer(this, game::tick, 1L, 1L);

        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            var startCmd = Commands.literal("start")
                .requires(src -> src.getSender().hasPermission("rims.admin"))
                .executes(ctx -> {
                    if (ctx.getSource().getSender() instanceof Player p) {
                        modeGui.open(p);
                    } else {
                        game.broadcastModeSelector();
                    }
                    return Command.SINGLE_SUCCESS;
                });
            for (DuelMode m : DuelMode.values()) {
                startCmd.then(Commands.literal(m.key()).executes(ctx -> {
                    game.startSignup(m);
                    return Command.SINGLE_SUCCESS;
                }));
            }

            var modeCmd = Commands.literal("mode")
                .executes(ctx -> {
                    if (ctx.getSource().getSender() instanceof Player p) {
                        modeGui.open(p);
                    } else {
                        game.broadcastModeSelector();
                    }
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.argument("player", StringArgumentType.word())
                    .requires(src -> src.getSender().hasPermission("rims.admin"))
                    .executes(ctx -> {
                        Player target = Bukkit.getPlayerExact(StringArgumentType.getString(ctx, "player"));
                        if (target != null) {
                            modeGui.open(target);
                        }
                        return Command.SINGLE_SUCCESS;
                    }));

            event.registrar().register(
                Commands.literal("duel")
                    .then(startCmd)
                    .then(modeCmd)
                    .then(Commands.literal("join")
                        .executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) {
                                core.signup().join(p, GameId.DUEL);
                            }
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("leave")
                        .executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) {
                                core.signup().leaveGame(p, GameId.DUEL);
                            }
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("spec")
                        .executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) game.joinSpectate(p);
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("unspec")
                        .executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) game.leaveSpectate(p);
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
                            ctx.getSource().getSender().sendMessage(Component.text("[Duel] " + game.probeSummary(), NamedTextColor.AQUA));
                            return Command.SINGLE_SUCCESS;
                        }))
                    .build(),
                "R.I.M.S. 1v1 Duel commands"
            );
        });

        getLogger().info("RIMSDuel v" + getPluginMeta().getVersion() + " enabled.");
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
            core.games().unregister(GameId.DUEL);
            core.reloads().unregister("RIMSDuel");
        }
    }
}
