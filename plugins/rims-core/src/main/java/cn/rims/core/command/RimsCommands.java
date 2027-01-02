package cn.rims.core.command;

import cn.rims.core.RimsCorePlugin;
import cn.rims.core.game.RimsGame;
import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.tree.LiteralCommandNode;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import io.papermc.paper.command.brigadier.Commands;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.List;

/**
 * /rims 统一核心命令（signup / plan / music / dim / probe）。
 */
public final class RimsCommands {
    private RimsCommands() {}

    public static LiteralCommandNode<CommandSourceStack> buildLobbyShortcut(RimsCorePlugin core, String alias) {
        return Commands.literal(alias)
            .executes(ctx -> {
                if (ctx.getSource().getSender() instanceof Player player) {
                    core.signup().leave(player);
                    core.cleanup().returnToLobbyOrDefer(player.getUniqueId(), true);
                    player.sendMessage(Component.text("[RIMS] 已返回大厅。", NamedTextColor.GREEN));
                }
                return Command.SINGLE_SUCCESS;
            })
            .build();
    }

    public static LiteralCommandNode<CommandSourceStack> build(RimsCorePlugin core) {
        return Commands.literal("rims")
            .then(Commands.literal("signup")
                .then(Commands.literal("join")
                    .executes(ctx -> {
                        if (ctx.getSource().getSender() instanceof Player player) {
                            core.signup().joinCurrentPlan(player);
                        }
                        return Command.SINGLE_SUCCESS;
                    }))
                .then(Commands.literal("leave")
                    .executes(ctx -> {
                        if (ctx.getSource().getSender() instanceof Player player) {
                            core.signup().leave(player);
                        }
                        return Command.SINGLE_SUCCESS;
                    }))
                .then(Commands.literal("status")
                    .executes(ctx -> {
                        CommandSender sender = ctx.getSource().getSender();
                        sender.sendMessage(Component.text("[RIMS] " + core.plan().statusSummary(), NamedTextColor.AQUA));
                        for (RimsGame game : core.games().all()) {
                            int cnt = core.signup().countOnlinePending(game.id());
                            sender.sendMessage(Component.text(" - " + game.id().displayName() + "：候场 " + cnt + " 人（" + game.minPlayers() + "~" + game.maxPlayers() + "）", NamedTextColor.GRAY));
                        }
                        return Command.SINGLE_SUCCESS;
                    }))
            )
            .then(Commands.literal("plan")
                .then(Commands.literal("status")
                    .executes(ctx -> {
                        ctx.getSource().getSender().sendMessage(Component.text("[RIMS] " + core.plan().statusSummary(), NamedTextColor.AQUA));
                        return Command.SINGLE_SUCCESS;
                    }))
                .then(Commands.literal("cancel")
                    .requires(src -> src.getSender().hasPermission("rims.admin"))
                    .executes(ctx -> {
                        boolean ok = core.plan().cancel(null);
                        ctx.getSource().getSender().sendMessage(Component.text(
                            ok ? "[RIMS] 已取消当前开场计划。" : "[RIMS] 当前没有在途开场计划。",
                            ok ? NamedTextColor.GREEN : NamedTextColor.YELLOW
                        ));
                        return Command.SINGLE_SUCCESS;
                    }))
            )
            .then(Commands.literal("music")
                .then(Commands.literal("status")
                    .executes(ctx -> {
                        ctx.getSource().getSender().sendMessage(Component.text("[RIMS] " + core.music().statusSummary(), NamedTextColor.AQUA));
                        return Command.SINGLE_SUCCESS;
                    }))
                .then(Commands.literal("stop")
                    .requires(src -> src.getSender().hasPermission("rims.admin"))
                    .executes(ctx -> {
                        core.music().stopAll();
                        ctx.getSource().getSender().sendMessage(Component.text("[RIMS] 已停止所有 RIMS 音乐。", NamedTextColor.GREEN));
                        return Command.SINGLE_SUCCESS;
                    }))
                .then(Commands.literal("lobby")
                    .requires(src -> src.getSender().hasPermission("rims.admin"))
                    .executes(ctx -> {
                        core.music().playLobby();
                        ctx.getSource().getSender().sendMessage(Component.text("[RIMS] 已触发随机大厅曲。", NamedTextColor.GREEN));
                        return Command.SINGLE_SUCCESS;
                    }))
            )
            .then(Commands.literal("dim")
                .then(Commands.literal("where")
                    .executes(ctx -> {
                        if (ctx.getSource().getSender() instanceof Player player) {
                            player.sendMessage(Component.text("[RIMS] 当前所在世界：" + player.getWorld().getName(), NamedTextColor.AQUA));
                        }
                        return Command.SINGLE_SUCCESS;
                    }))
                .then(Commands.literal("back")
                    .executes(ctx -> {
                        if (ctx.getSource().getSender() instanceof Player player) {
                            core.dimensions().sendToLobby(player);
                            player.sendMessage(Component.text("[RIMS] 已返回主世界等待区。", NamedTextColor.GREEN));
                        }
                        return Command.SINGLE_SUCCESS;
                    }))
                .then(Commands.literal("evacuate")
                    .requires(src -> src.getSender().hasPermission("rims.admin"))
                    .executes(ctx -> {
                        int moved = core.dimensions().evacuateAllArenas();
                        ctx.getSource().getSender().sendMessage(Component.text("[RIMS] 已撤离 " + moved + " 名场地内玩家回主世界。", NamedTextColor.GREEN));
                        return Command.SINGLE_SUCCESS;
                    }))
            )
            .then(Commands.literal("probe")
                .requires(src -> src.getSender().hasPermission("rims.admin"))
                .executes(ctx -> {
                    runProbeAll(core, ctx.getSource().getSender());
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.literal("all")
                    .executes(ctx -> {
                        runProbeAll(core, ctx.getSource().getSender());
                        return Command.SINGLE_SUCCESS;
                    }))
                .then(Commands.literal("anomaly")
                    .executes(ctx -> {
                        runProbeAnomalies(core, ctx.getSource().getSender());
                        return Command.SINGLE_SUCCESS;
                    }))
            )
            .then(Commands.literal("reload")
                .requires(src -> src.getSender().hasPermission("rims.admin"))
                .executes(ctx -> {
                    int n = core.reloads().reloadAll();
                    ctx.getSource().getSender().sendMessage(Component.text("[RIMS] 已热重载全部已注册插件配置（共 " + n + " 个）。", NamedTextColor.GREEN));
                    return Command.SINGLE_SUCCESS;
                })
                .then(Commands.argument("plugin", StringArgumentType.word())
                    .executes(ctx -> {
                        String target = StringArgumentType.getString(ctx, "plugin");
                        boolean ok = core.reloads().reload(target);
                        ctx.getSource().getSender().sendMessage(Component.text(
                            ok ? "[RIMS] 已热重载插件配置：" + target : "[RIMS] 未找到已启用的插件：" + target,
                            ok ? NamedTextColor.GREEN : NamedTextColor.RED
                        ));
                        return Command.SINGLE_SUCCESS;
                    }))
            )
            .build();
    }

    private static void runProbeAll(RimsCorePlugin core, CommandSender sender) {
        sender.sendMessage(Component.text("===== R.I.M.S. 只读探针 =====", NamedTextColor.GOLD));
        sender.sendMessage(Component.text("• " + core.plan().statusSummary(), NamedTextColor.AQUA));
        sender.sendMessage(Component.text("• " + core.music().statusSummary(), NamedTextColor.AQUA));
        sender.sendMessage(Component.text("• 已注册场地世界：" + core.dimensions().managedArenas().keySet(), NamedTextColor.GRAY));
        for (RimsGame game : core.games().all()) {
            sender.sendMessage(Component.text("• " + game.probeSummary(), NamedTextColor.WHITE));
        }
        runProbeAnomalies(core, sender);
    }

    private static void runProbeAnomalies(RimsCorePlugin core, CommandSender sender) {
        List<String> anomalies = new ArrayList<>();
        for (RimsGame game : core.games().all()) {
            anomalies.addAll(game.probeAnomalies());
        }
        if (anomalies.isEmpty()) {
            sender.sendMessage(Component.text("✓ 异常自检：无异常。", NamedTextColor.GREEN));
        } else {
            sender.sendMessage(Component.text("✗ 异常自检发现 " + anomalies.size() + " 项问题：", NamedTextColor.RED));
            for (String item : anomalies) {
                sender.sendMessage(Component.text("  - " + item, NamedTextColor.RED));
            }
        }
    }
}
