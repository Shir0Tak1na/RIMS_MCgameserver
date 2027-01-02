package cn.rims.bridge;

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

public final class BridgePlugin extends JavaPlugin {
    private BridgeGame game;
    private BukkitTask tickTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        RimsCorePlugin core = RimsCorePlugin.get();
        this.game = new BridgeGame(this, core);
        core.games().register(game);
        core.reloads().register("RIMSBridge", this::reloadConfig);
        core.placeholders().register("bridge_state", p -> game.stateLabel());
        core.placeholders().register("bridge_red", p -> String.valueOf(game.redScore()));
        core.placeholders().register("bridge_blue", p -> String.valueOf(game.blueScore()));
        core.placeholders().register("bridge_goal", p -> String.valueOf(game.goalScore()));
        core.placeholders().register("bridge_team", game::teamOf);
        Bukkit.getPluginManager().registerEvents(game, this);
        this.tickTask = Bukkit.getScheduler().runTaskTimer(this, game::tick, 1L, 1L);

        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
            event.registrar().register(
                Commands.literal("bridge")
                    .then(Commands.literal("start")
                        .requires(src -> src.getSender().hasPermission("rims.admin"))
                        .executes(ctx -> {
                            game.startSignup();
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("test")
                        .requires(src -> src.getSender().hasPermission("rims.admin"))
                        .executes(ctx -> {
                            game.startTest();
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("join")
                        .executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) {
                                core.signup().join(p, GameId.BRIDGE);
                            }
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("leave")
                        .executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) {
                                core.signup().leaveGame(p, GameId.BRIDGE);
                            }
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("team")
                        .then(Commands.literal("red").executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) game.selectTeam(p, BridgeGame.Team.RED);
                            return Command.SINGLE_SUCCESS;
                        }))
                        .then(Commands.literal("blue").executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) game.selectTeam(p, BridgeGame.Team.BLUE);
                            return Command.SINGLE_SUCCESS;
                        }))
                        .then(Commands.literal("clear").executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) game.selectTeam(p, null);
                            return Command.SINGLE_SUCCESS;
                        })))
                    .then(Commands.literal("stop")
                        .requires(src -> src.getSender().hasPermission("rims.admin"))
                        .executes(ctx -> {
                            game.stopGame(false);
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("status")
                        .executes(ctx -> {
                            ctx.getSource().getSender().sendMessage(Component.text("[战桥] " + game.probeSummary(), NamedTextColor.AQUA));
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("debug")
                        .requires(src -> src.getSender().hasPermission("rims.admin"))
                        .then(Commands.literal("build").executes(ctx -> {
                            boolean ok = game.debugBuildNow();
                            ctx.getSource().getSender().sendMessage(Component.text(
                                ok ? "[战桥] 已按 5 段模板重建战场。" : "[战桥] 战场重建失败，请检查日志。",
                                ok ? NamedTextColor.GREEN : NamedTextColor.RED
                            ));
                            return Command.SINGLE_SUCCESS;
                        }))
                        .then(Commands.literal("score_red").executes(ctx -> {
                            game.scoreFor(BridgeGame.Team.RED, "DEBUG");
                            return Command.SINGLE_SUCCESS;
                        }))
                        .then(Commands.literal("score_blue").executes(ctx -> {
                            game.scoreFor(BridgeGame.Team.BLUE, "DEBUG");
                            return Command.SINGLE_SUCCESS;
                        })))
                    .build(),
                "R.I.M.S. The Bridge commands"
            )
        );

        getLogger().info("RIMSBridge v" + getPluginMeta().getVersion() + " enabled.");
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
            core.games().unregister(GameId.BRIDGE);
            core.reloads().unregister("RIMSBridge");
        }
    }
}
