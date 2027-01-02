package cn.rims.pit;

import cn.rims.core.RimsCorePlugin;
import com.mojang.brigadier.Command;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

public final class PitPlugin extends JavaPlugin {
    private PitProfileStore profiles;
    private PitSession session;
    private BukkitTask tickTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        RimsCorePlugin core = RimsCorePlugin.get();
        this.profiles = new PitProfileStore(getDataFolder());
        this.session = new PitSession(this, core, profiles);

        Bukkit.getPluginManager().registerEvents(session, this);
        core.transfer().registerPitLeaveHandler(session::leaveIfPresent);
        core.reloads().register("RIMSPit", this::reloadConfig);
        core.placeholders().register("pit_level", p -> p == null ? "0" : String.valueOf(profiles.get(p.getUniqueId()).level));
        core.placeholders().register("pit_gold", p -> p == null ? "0" : String.valueOf(profiles.get(p.getUniqueId()).gold));
        core.placeholders().register("pit_prestige", p -> p == null ? "0" : String.valueOf(profiles.get(p.getUniqueId()).prestige));
        core.placeholders().register("pit_kills", p -> p == null ? "0" : String.valueOf(profiles.get(p.getUniqueId()).kills));
        this.tickTask = Bukkit.getScheduler().runTaskTimer(this, session::tick, 1L, 1L);

        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event ->
            event.registrar().register(
                Commands.literal("pit")
                    .then(Commands.literal("start")
                        .executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) session.join(p);
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("join")
                        .executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) session.join(p);
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("leave")
                        .executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) session.leave(p);
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("shop")
                        .executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) session.openShop(p);
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("buy")
                        .then(Commands.literal("gapple").executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) session.buyItem(p, "gapple");
                            return Command.SINGLE_SUCCESS;
                        }))
                        .then(Commands.literal("pearl").executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) session.buyItem(p, "pearl");
                            return Command.SINGLE_SUCCESS;
                        }))
                        .then(Commands.literal("steak").executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) session.buyItem(p, "steak");
                            return Command.SINGLE_SUCCESS;
                        }))
                        .then(Commands.literal("arrows").executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) session.buyItem(p, "arrows");
                            return Command.SINGLE_SUCCESS;
                        })))
                    .then(Commands.literal("prestige")
                        .executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) session.prestige(p);
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("stop")
                        .requires(src -> src.getSender().hasPermission("rims.admin"))
                        .executes(ctx -> {
                            session.stop(false);
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("status")
                        .executes(ctx -> {
                            ctx.getSource().getSender().sendMessage(Component.text("[天坑] " + session.statusSummary(), NamedTextColor.AQUA));
                            return Command.SINGLE_SUCCESS;
                        }))
                    .build(),
                "R.I.M.S. The Pit commands"
            )
        );

        getLogger().info("RIMSPit v" + getPluginMeta().getVersion() + " enabled.");
    }

    @Override
    public void onDisable() {
        if (tickTask != null) {
            tickTask.cancel();
            tickTask = null;
        }
        if (session != null) {
            session.stop(true);
        }
        if (profiles != null) {
            profiles.save();
        }
        RimsCorePlugin core = RimsCorePlugin.get();
        core.transfer().unregisterPitLeaveHandler();
        core.reloads().unregister("RIMSPit");
    }
}
