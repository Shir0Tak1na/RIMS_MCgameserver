package io.github.shir0tak1na.rims.core;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import io.github.shir0tak1na.rims.api.loot.LootTable;
import io.github.shir0tak1na.rims.api.runtime.LootPool;
import io.github.shir0tak1na.rims.services.loot.LootCatalogHost;
import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.random.RandomGenerator;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.HolderLookup;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.commands.arguments.IntegerArgument;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.permissions.Permissions;
import net.minecraft.util.Prediction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** Operator diagnostics for the authored loot table plus the weighted draw command that consumes it. */
final class RimsLootCommands {
    private RimsLootCommands() {}

    static void register(LootCatalogHost host) {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, selection) ->
                dispatcher.register(literal("rimsloot")
                        .executes(context -> help(context.getSource()))
                        .then(literal("list").executes(context -> list(host, context.getSource())))
                        .then(literal("show")
                                .then(argument("pool", IdentifierArgument.id())
                                        .executes(context -> show(host, context.getSource(),
                                                IdentifierArgument.getId(context, "pool").toString()))))
                        .then(literal("draw")
                                .executes(context -> draw(host, context.getSource(), 1))
                                .then(argument("count", IntegerArgument.integer(1, DRAW_MAX))
                                        .executes(context -> draw(host, context.getSource(),
                                                IntegerArgument.getInteger(context, "count")))))
                        .then(literal("reload").executes(context -> reload(host, context.getSource())))));
    }

    private static int help(CommandSourceStack source) {
        source.sendSuccess(() -> RimsFeedback.help(
                "[RIMS] /rimsloot list | show <pool> | draw [count] | reload (op level 2)"), false);
        return 1;
    }

    /** Largest accepted value of {@code /rimsloot draw <count>}. */
    static final int DRAW_MAX = 64;
    /** Conventional demo root pool; when it is declared every other root is ignored. */
    static final String DRAW_ROOT_POOL = "rims:pubb/draw";

    /** Root a draw starts from: the conventional demo pool, else the single root the table declares. */
    private static String drawRoot(LootTable table) {
        if (table.catalog().pools().containsKey(DRAW_ROOT_POOL)) return DRAW_ROOT_POOL;
        List<String> roots = table.roots();
        return roots.size() == 1 ? roots.getFirst() : null;
    }

    /**
     * Runs {@code draws} weighted draws from the resolved root. A player receives the items (inventory first,
     * drop second) and one chat line per draw; the console and RCON receive the same lines but no items.
     */
    private static int draw(LootCatalogHost host, CommandSourceStack source, int draws) {
        LootTable table = host.current().orElse(null);
        if (table == null) {
            source.sendFailure(RimsFeedback.failure(RimsLootFormat.noActiveTable()));
            return 0;
        }
        String root = drawRoot(table);
        if (root == null) {
            source.sendFailure(RimsFeedback.failure(RimsLootFormat.drawRootUnresolved(table.roots())));
            return 0;
        }
        ServerPlayer player = source.getPlayer();
        // The running server owns the data-driven enchantment registry; the draw applies modifiers against it.
        HolderLookup.Provider registries = source.getServer().registryAccess();
        RandomGenerator random = ThreadLocalRandom.current();
        for (int index = 1; index <= draws; index++) {
            int ordinal = index;
            LootTable.DrawResult result;
            try {
                result = table.draw(random, root);
            } catch (IllegalArgumentException | IllegalStateException rejected) {
                source.sendFailure(RimsFeedback.failure(
                        RimsLootFormat.drawFailedLine(ordinal, String.valueOf(rejected.getMessage()))));
                return 0;
            }
            Identifier itemId = Identifier.tryParse(result.itemId());
            Item item = itemId == null ? null : BuiltInRegistries.ITEM.getValue(itemId);
            if (player == null) {
                // Console and RCON never receive items: the draw is reported with the modifiers it rolled.
                List<String> summary = List.of();
                List<LootModifierApplier.Skip> skips = List.of();
                if (item != null && item != Items.AIR) {
                    LootModifierApplier.Applied rolled = LootModifierApplier.apply(
                            new ItemStack(item, result.count()), result.modifiers(), registries, random);
                    summary = rolled.descriptions();
                    skips = rolled.skips();
                }
                List<String> reportedSummary = summary;
                List<LootModifierApplier.Skip> reportedSkips = skips;
                source.sendSuccess(() -> RimsFeedback.successWithFailureSuffix(
                        RimsLootFormat.drawLine(ordinal, result.itemId(), result.count(), reportedSummary),
                        RimsLootFormat.skipSuffix(reportedSkips)), false);
                continue;
            }
            if (item == null || item == Items.AIR) {
                source.sendFailure(RimsFeedback.failure(RimsLootFormat.drawUnknownItem(result.itemId())));
                return 0;
            }
            // A drawn stack is enriched before it reaches the inventory, so a partial grant still carries
            // the same enchantments, damage and lore on every split-off stack.
            LootModifierApplier.Applied enriched = LootModifierApplier.apply(new ItemStack(item, result.count()),
                    result.modifiers(), registries, random);
            boolean dropped = grant(player, enriched.stack());
            player.sendSystemMessage(RimsFeedback.successWithFailureSuffix(
                    RimsLootFormat.drawLine(ordinal, result.itemId(), result.count(), enriched.descriptions()),
                    RimsLootFormat.skipSuffix(enriched.skips())));
            if (dropped) {
                player.sendSystemMessage(RimsFeedback.warning(
                        RimsLootFormat.drawDroppedLine(result.itemId(), result.count())));
            }
        }
        return draws;
    }

    /** Adds every stack that fits to the real inventory and drops the remainder as an item entity. */
    private static boolean grant(ServerPlayer player, ItemStack template) {
        int chunkSize = Math.max(1, template.getMaxStackSize());
        int remaining = template.getCount();
        boolean droppedAny = false;
        while (remaining > 0) {
            int chunk = Math.min(remaining, chunkSize);
            ItemStack stack = template.copyWithCount(chunk);
            if (!player.getInventory().add(stack)) {
                player.drop(stack.copy(), false, Prediction.SERVER_ONLY);
                droppedAny = true;
            }
            remaining -= chunk;
        }
        return droppedAny;
    }

    private static int list(LootCatalogHost host, CommandSourceStack source) {
        LootTable table = host.current().orElse(null);
        if (table == null) {
            source.sendFailure(RimsFeedback.failure(RimsLootFormat.noActiveTable()));
            return 0;
        }
        source.sendSuccess(() -> RimsFeedback.success(RimsLootFormat.listHeader(host.generation(),
                table.poolCount(), table.contentHash())), false);
        for (LootPool pool : table.catalog().pools().values()) {
            source.sendSuccess(() -> RimsFeedback.detail(
                    RimsLootFormat.listPool(pool, table.counts(pool.id()))), false);
        }
        return 1;
    }

    private static int show(LootCatalogHost host, CommandSourceStack source, String poolId) {
        LootTable table = host.current().orElse(null);
        if (table == null) {
            source.sendFailure(RimsFeedback.failure(RimsLootFormat.noActiveTable()));
            return 0;
        }
        LootPool pool = table.catalog().pool(poolId).orElse(null);
        if (pool == null) {
            source.sendFailure(RimsFeedback.failure(RimsLootFormat.unknownPool(poolId)));
            return 0;
        }
        source.sendSuccess(() -> RimsFeedback.success(
                RimsLootFormat.showHeader(pool, table.counts(poolId))), false);
        for (String line : RimsLootFormat.showEntries(pool, table.counts(poolId), table.modifiers(poolId))) {
            source.sendSuccess(() -> RimsFeedback.detail(line), false);
        }
        return 1;
    }

    private static int reload(LootCatalogHost host, CommandSourceStack source) {
        // Check in the handler: MC 26.4/Fabric command metadata accepts only vanilla permission checks here.
        if (!source.permissions().hasPermission(Permissions.COMMANDS_GAMEMASTER)) {
            source.sendFailure(RimsFeedback.failure(
                    "[RIMS] Reload requires gamemaster command permission (op level 2)."));
            return 0;
        }
        LootCatalogHost.ReloadResult result = host.reload();
        if (result.accepted()) {
            source.sendSuccess(() -> RimsFeedback.success("[RIMS] Loaded " + result.activePools()
                    + " loot pool(s) from " + result.filesRead() + " file(s); generation "
                    + result.activeGeneration() + ", hash " + result.contentHash() + "."), true);
            return 1;
        }
        source.sendFailure(RimsFeedback.failure("[RIMS] Reload rejected; generation "
                + result.activeGeneration() + " with " + result.activePools()
                + " pool(s) remains active. Issues: " + result.diagnostics().size()
                + " (full details in server log)."));
        for (String diagnostic : result.diagnostics()) {
            source.sendFailure(RimsFeedback.detail("[RIMS]   " + diagnostic));
        }
        return 0;
    }
}
