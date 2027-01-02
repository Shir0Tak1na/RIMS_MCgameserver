package cn.rims.colorparty;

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

public final class ColorPartyPlugin extends JavaPlugin {
    private ColorPartyGame game;
    private BukkitTask tickTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        RimsCorePlugin core = RimsCorePlugin.get();
        this.game = new ColorPartyGame(this, core);
        core.games().register(game);
        core.reloads().register("RIMSColorParty", this::reloadConfig);
        core.placeholders().register("cp_state", p -> game.stateLabel());
        core.placeholders().register("cp_round", p -> String.valueOf(game.roundNumber()));
        core.placeholders().register("cp_alive", p -> String.valueOf(game.aliveCount()));
        core.placeholders().register("cp_color", p -> game.targetColorName());
        Bukkit.getPluginManager().registerEvents(game, this);

        this.tickTask = Bukkit.getScheduler().runTaskTimer(this, game::tick, 1L, 1L);

        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
            event.registrar().register(
                Commands.literal("colorparty")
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
                                core.signup().join(p, GameId.COLORPARTY);
                            }
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("leave")
                        .executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) {
                                core.signup().leaveGame(p, GameId.COLORPARTY);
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
                            ctx.getSource().getSender().sendMessage(Component.text("[色盲派对] " + game.probeSummary(), NamedTextColor.AQUA));
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("debug")
                        .requires(src -> src.getSender().hasPermission("rims.admin"))
                        .then(Commands.literal("build")
                            .executes(ctx -> {
                                game.debugBuildNow();
                                ctx.getSource().getSender().sendMessage(Component.text("[色盲派对] 棋盘已立即重建。", NamedTextColor.GREEN));
                                return Command.SINGLE_SUCCESS;
                            }))
                        .then(Commands.literal("skip")
                            .executes(ctx -> {
                                boolean ok = game.debugSkipRound();
                                ctx.getSource().getSender().sendMessage(Component.text(
                                    ok ? "[色盲派对] 已触发立即坍塌。" : "[色盲派对] 当前不在等待寻色阶段。",
                                    ok ? NamedTextColor.GREEN : NamedTextColor.YELLOW
                                ));
                                return Command.SINGLE_SUCCESS;
                            })))
                    .build(),
                "R.I.M.S. ColorParty Minigame commands"
            )
        );

        getLogger().info("RIMSColorParty v" + getPluginMeta().getVersion() + " enabled.");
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
            core.games().unregister(GameId.COLORPARTY);
            core.reloads().unregister("RIMSColorParty");
        }
    }
}
