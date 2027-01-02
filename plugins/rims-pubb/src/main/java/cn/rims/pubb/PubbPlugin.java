package cn.rims.pubb;

import cn.rims.core.RimsCorePlugin;
import cn.rims.core.game.GameId;
import com.mojang.brigadier.Command;
import io.papermc.paper.command.brigadier.Commands;
import io.papermc.paper.plugin.lifecycle.event.types.LifecycleEvents;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.inventory.RecipeChoice;
import org.bukkit.inventory.ShapedRecipe;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;

import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;

public final class PubbPlugin extends JavaPlugin {
    private PubbItemSystem itemSystem;
    private PubbGame game;
    private BukkitTask tickTask;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        installNativeLootDatapack();
        RimsCorePlugin core = RimsCorePlugin.get();
        this.itemSystem = new PubbItemSystem(this);
        this.game = new PubbGame(this, core, itemSystem);
        this.itemSystem.bindGuards(game::isInCombatPhase, game::isActiveParticipant);
        core.games().register(game);
        core.reloads().register("RIMSPubb", () -> {
            reloadConfig();
            game.reloadZoneParams();
        });
        core.placeholders().register("pubb_state", p -> game.stateLabel());
        core.placeholders().register("pubb_stage", p -> String.valueOf(game.zoneStage()));
        core.placeholders().register("pubb_alive", p -> String.valueOf(game.aliveCount()));
        core.placeholders().register("pubb_timer", p -> game.remainingSeconds() + "s");
        core.placeholders().register("pubb_center", game::formatZoneCenterFor);
        core.placeholders().register("pubb_airdrop", game::formatAirDropFor);
        Bukkit.getPluginManager().registerEvents(itemSystem, this);
        Bukkit.getPluginManager().registerEvents(game, this);
        this.tickTask = Bukkit.getScheduler().runTaskTimer(this, game::tick, 1L, 1L);
        registerTacticRecipes();

        getLifecycleManager().registerEventHandler(LifecycleEvents.COMMANDS, event -> {
            var giveRocket = Commands.literal("rocket");
            for (PubbItemSystem.RocketType t : PubbItemSystem.RocketType.values()) {
                giveRocket.then(Commands.literal(t.name().toLowerCase()).executes(ctx -> {
                    if (ctx.getSource().getSender() instanceof Player p) {
                        p.getInventory().addItem(itemSystem.createRocket(t));
                    }
                    return Command.SINGLE_SUCCESS;
                }));
            }
            var giveTrap = Commands.literal("trap");
            for (PubbItemSystem.TrapType t : PubbItemSystem.TrapType.values()) {
                giveTrap.then(Commands.literal(t.name().toLowerCase()).executes(ctx -> {
                    if (ctx.getSource().getSender() instanceof Player p) {
                        p.getInventory().addItem(itemSystem.createTrap(t));
                    }
                    return Command.SINGLE_SUCCESS;
                }));
            }
            var giveInterfere = Commands.literal("interfere");
            for (PubbItemSystem.InterfereType t : PubbItemSystem.InterfereType.values()) {
                giveInterfere.then(Commands.literal(t.name().toLowerCase()).executes(ctx -> {
                    if (ctx.getSource().getSender() instanceof Player p) {
                        p.getInventory().addItem(itemSystem.createInterfere(t));
                    }
                    return Command.SINGLE_SUCCESS;
                }));
            }

            var giveInfinite = Commands.literal("infinite");
            for (String k : new String[]{"cobblestone", "water", "lava", "milk", "snow", "ladder", "web", "wind", "random"}) {
                giveInfinite.then(Commands.literal(k).executes(ctx -> {
                    if (ctx.getSource().getSender() instanceof Player p) {
                        p.getInventory().addItem(itemSystem.createInfiniteUtility(k));
                    }
                    return Command.SINGLE_SUCCESS;
                }));
            }

            event.registrar().register(
                Commands.literal("pubb")
                    .then(Commands.literal("start")
                        .requires(src -> src.getSender().hasPermission("rims.admin"))
                        .executes(ctx -> {
                            game.startSignup();
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("run")
                        .requires(src -> src.getSender().hasPermission("rims.admin"))
                        .executes(ctx -> {
                            game.startDirectRun();
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("join")
                        .executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) {
                                core.signup().join(p, GameId.PUBB);
                            }
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("leave")
                        .executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) {
                                core.signup().leaveGame(p, GameId.PUBB);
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
                            ctx.getSource().getSender().sendMessage(Component.text("[PUBB] " + game.probeSummary(), NamedTextColor.AQUA));
                            return Command.SINGLE_SUCCESS;
                        }))
                    .then(Commands.literal("give")
                        .requires(src -> src.getSender().hasPermission("rims.admin"))
                        .then(giveRocket)
                        .then(giveTrap)
                        .then(giveInterfere)
                        .then(giveInfinite)
                        .then(Commands.literal("tracker").executes(ctx -> {
                            if (ctx.getSource().getSender() instanceof Player p) {
                                p.getInventory().addItem(itemSystem.createTracker());
                            }
                            return Command.SINGLE_SUCCESS;
                        })))
                    .then(Commands.literal("debug")
                        .requires(src -> src.getSender().hasPermission("rims.admin"))
                        .then(Commands.literal("mapgen").executes(ctx -> {
                            game.debugBuildMap();
                            return Command.SINGLE_SUCCESS;
                        }))
                        .then(Commands.literal("airdrop").executes(ctx -> {
                            game.debugDropAirDrop();
                            return Command.SINGLE_SUCCESS;
                        }))
                        .then(Commands.literal("nextphase").executes(ctx -> {
                            game.debugNextPhase();
                            return Command.SINGLE_SUCCESS;
                        })))
                    .build(),
                "R.I.M.S. PUBB Battle Royale commands"
            );
        });

        getLogger().info("RIMSPubb v" + getPluginMeta().getVersion() + " enabled (31 terrain modules + custom zone engine + tactic recipes).");
    }

    /**
     * 将内置的 503 份原版纯 JSON 战利品表（零 mcfunction、零 tick 开销）自动释放到主世界 datapacks 目录，
     * 供 Paper 原生 LootTable 懒加载引擎 1:1 直接调用。
     */
    private void installNativeLootDatapack() {
        if (Bukkit.getWorlds().isEmpty()) return;
        File datapacksDir = new File(Bukkit.getWorlds().getFirst().getWorldFolder(), "datapacks");
        File target = new File(datapacksDir, "rims_pubb_loot.zip");
        try (InputStream in = getResource("datapacks/rims_pubb_loot.zip")) {
            if (in == null) {
                getLogger().warning("未在 jar 内找到 datapacks/rims_pubb_loot.zip，将回退到 Java 战利品引擎。");
                return;
            }
            byte[] bytes = in.readAllBytes();
            boolean needWrite = !target.exists() || target.length() != bytes.length;
            if (needWrite) {
                datapacksDir.mkdirs();
                Files.write(target.toPath(), bytes);
                getLogger().info("已释放原版 1:1 PUBB 战利品数据包至: " + target.getAbsolutePath());
            }
            if (Bukkit.getLootTable(new NamespacedKey("pubb", "draw/rare")) == null) {
                getLogger().info("检测到原版 pubb:draw/* 战利品表尚未载入，正在触发 Bukkit.reloadData() 加载...");
                Bukkit.reloadData();
            }
            boolean loaded = Bukkit.getLootTable(new NamespacedKey("pubb", "draw/rare")) != null;
            getLogger().info("PUBB 原生 1:1 战利品表引擎状态: " + (loaded ? "已就绪 (pubb:draw/*)" : "未就绪，回退 Java 引擎"));
        } catch (Throwable t) {
            getLogger().warning("释放原版 PUBB 战利品数据包失败: " + t.getMessage());
        }
    }

    private void registerTacticRecipes() {
        registerRecipe("recipe_panzerfaust", itemSystem.createRocket(PubbItemSystem.RocketType.PANZER),
            new String[]{"IGI", "CTC", "IGI"}, 'I', Material.IRON_INGOT, 'G', Material.GUNPOWDER, 'C', Material.COPPER_INGOT, 'T', Material.TNT);
        registerRecipe("recipe_cluster", itemSystem.createRocket(PubbItemSystem.RocketType.CLUSTER),
            new String[]{"GTG", "TCT", "GTG"}, 'G', Material.GUNPOWDER, 'T', Material.TNT, 'C', Material.CROSSBOW);
        RecipeChoice.MaterialChoice coals = new RecipeChoice.MaterialChoice(Material.COAL, Material.CHARCOAL);
        RecipeChoice.MaterialChoice pickaxes = new RecipeChoice.MaterialChoice(
            Material.WOODEN_PICKAXE, Material.STONE_PICKAXE, Material.IRON_PICKAXE,
            Material.GOLDEN_PICKAXE, Material.DIAMOND_PICKAXE, Material.NETHERITE_PICKAXE
        );
        registerRecipe("recipe_trap_mine", itemSystem.createTrap(PubbItemSystem.TrapType.MINE),
            new String[]{"DED", "BAB", "CCC"}, 'A', Material.REDSTONE_BLOCK, 'B', Material.QUARTZ, 'C', Material.TNT, 'D', coals, 'E', Material.GUNPOWDER);
        registerRecipe("recipe_trap_pitfall", itemSystem.createTrap(PubbItemSystem.TrapType.PITFALL),
            new String[]{"DED", "BAB", "CCC"}, 'A', Material.REDSTONE_BLOCK, 'B', Material.QUARTZ, 'C', Material.FLINT, 'D', Material.REDSTONE_TORCH, 'E', pickaxes);
        registerRecipe("recipe_trap_dread", itemSystem.createTrap(PubbItemSystem.TrapType.DREAD),
            new String[]{"DED", "BAB", "CCC"}, 'A', Material.REDSTONE_BLOCK, 'B', Material.QUARTZ, 'C', Material.SLIME_BALL, 'D', Material.REDSTONE_TORCH, 'E', coals);
        registerRecipe("recipe_trap_reveal", itemSystem.createTrap(PubbItemSystem.TrapType.REVEAL),
            new String[]{"DDD", "BAB", "CCC"}, 'A', Material.REDSTONE_BLOCK, 'B', Material.REDSTONE_TORCH, 'C', Material.STRING, 'D', Material.QUARTZ);
        registerRecipe("recipe_tracker", itemSystem.createTracker(),
            new String[]{" R ", "RCR", " R "}, 'R', Material.REDSTONE, 'C', Material.COMPASS);
    }

    private void registerRecipe(String keyName, org.bukkit.inventory.ItemStack result, String[] shape, Object... ingredients) {
        NamespacedKey key = new NamespacedKey(this, keyName);
        Bukkit.removeRecipe(key);
        ShapedRecipe recipe = new ShapedRecipe(key, result);
        recipe.shape(shape);
        for (int i = 0; i < ingredients.length; i += 2) {
            char c = (Character) ingredients[i];
            Object val = ingredients[i + 1];
            if (val instanceof RecipeChoice choice) {
                recipe.setIngredient(c, choice);
            } else {
                recipe.setIngredient(c, (Material) val);
            }
        }
        Bukkit.addRecipe(recipe);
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
            core.games().unregister(GameId.PUBB);
            core.reloads().unregister("RIMSPubb");
        }
    }
}
