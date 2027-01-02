package cn.rims.fbo;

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

public final class FboPlugin extends JavaPlugin {
    private FboGame game;
    private BukkitTask tickTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        RimsCorePlugin core = RimsCorePlugin.get();
        this.game = new FboGame(this, core);
        core.games().register(game);
        core.reloads().register("RIMSFbo", this::reloadConfig);
        core.placeholders().register("fbo_state", p -> game.stateLabel());
        core.placeholders().register("fbo_mode", p -> game.modeLabel());
        core.placeholders().register("fbo_map", p -> game.mapLabel());
        core.placeholders().register("fbo_alive", p -> String.valueOf(game.aliveCount()));
        core.placeholders().register("fbo_time", p -> game.remainingSeconds() + "s");
        Bukkit.getPluginManager().registerEvents(game, this);
        this.tickTask = Bukkit.getScheduler().runTaskTimer(this, game::tick, 1L, 1L);

        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
            event.registrar().register(
                Commands.literal("fbo")
                    .then(Commands.literal("start")
                        .requires(src -> src.getSender().hasPermission("rims.admin"))
                        .executes(ctx -> {
                            game.startSignup(FboGame.Mode.RANDOM);
                            return Command.SINGLE_SUCCESS;
                        })
                        .then(Commands.literal("random").executes(ctx -> {
                            game.startSignup(FboGame.Mode.RANDOM);
                            return Command.SINGLE_SUCCESS;
                        }))
                        .then(Commands.literal("to_death").executes(ctx -> {
                            game.startSignup(FboGame.Mode.TO_DEATH);
                            return Command.SINGLE_SUCCESS;
                        }))
                        .then(Commands.literal("to_top").executes(ctx -> {
                            game.startSignup(FboGame.Mode.TO_TOP);
                            return Command.SINGLE_SUCCESS;
                        })))
                    .then(Commands.literal("ministerstart")
                        .requires(src -> src.getSender().hasPermission("rims.admin"))
                        .executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) {
                                game.ministerStart(p, FboGame.Mode.RANDOM);
                            }
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("join")
                        .executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) {
                                core.signup().join(p, GameId.FBO);
                            }
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("leave")
                        .executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) {
                                core.signup().leaveGame(p, GameId.FBO);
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
                            ctx.getSource().getSender().sendMessage(Component.text("[FBO] " + game.probeSummary(), NamedTextColor.AQUA));
                            return Command.SINGLE_SUCCESS;
                        }))
                    .build(),
                "R.I.M.S. Force Back Others commands"
            )
        );

        getLogger().info("RIMSFbo v" + getPluginMeta().getVersion() + " enabled.");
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
            core.games().unregister(GameId.FBO);
            core.reloads().unregister("RIMSFbo");
        }
    }
}
