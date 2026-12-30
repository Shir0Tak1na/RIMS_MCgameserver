package io.github.shir0tak1na.rims.spike.items;

import static net.minecraft.commands.Commands.argument;
import static net.minecraft.commands.Commands.literal;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.TreeSet;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.IdentifierArgument;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Diagnostic-entry for the isolated RFM-012 experiment. Never bundled into the production mod. */
public final class RimsItemSpikeMod implements ModInitializer {
    public static final String MOD_ID = "rims-rfm012-spike";
    public static final Logger LOG = LoggerFactory.getLogger(MOD_ID);
    static final RimsItemId LAUNCHER = new RimsItemId("rims", "pubb/emt_launcher");
    static final RimsItemId COIN = new RimsItemId("rims", "general/coin");
    static final RimsItemId TICKET = new RimsItemId("rims", "misc/stacked_ticket");
    private volatile RimsItemSpikeService service;
    private volatile String selfCheckReport = "not-run";

    @Override public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registry, selection) ->
                dispatcher.register(literal("rimsitem").executes(ctx -> {
                    ctx.getSource().sendSuccess(() -> Component.literal("RIMS RFM-012 spike: /rimsitem inspect | give <player> <id>"), false);
                    return 1;
                }).then(literal("inspect").executes(ctx -> inspect(ctx.getSource().getPlayerOrException())))
                  .then(literal("give").then(argument("player", EntityArgument.player()).then(argument("id", IdentifierArgument.id()).executes(ctx -> {
                      ServerPlayer target = EntityArgument.getPlayer(ctx, "player");
                      RimsItemId id = RimsItemId.parse(IdentifierArgument.getId(ctx, "id").toString()).orElse(null);
                      if (id == null) { ctx.getSource().sendFailure(Component.literal("Unknown RIMS id")); return 0; }
                      try {
                          ItemStack stack = service.create(id, id.equals(COIN) ? Map.of("value", "1") : Map.of(), 1);
                          stack.set(DataComponents.CUSTOM_NAME, Component.literal("RIMS " + id + " [spike]"));
                          if (!target.getInventory().add(stack)) { ctx.getSource().sendFailure(Component.literal("Target inventory full")); return 0; }
                          ctx.getSource().sendSuccess(() -> Component.literal("Gave RFM-012 demo item " + id + " to " + target.getName().getString()), false);
                          return 1;
                      } catch (IllegalArgumentException rejected) {
                          ctx.getSource().sendFailure(Component.literal("Rejected: " + rejected.getMessage())); return 0;
                      }
                  }))))));
        ServerLifecycleEvents.SERVER_STARTED.register(server -> {
            // Do not touch item components in onInitialize: vanilla binds them during server bootstrap.
            RimsItemRegistry registry = RimsItemRegistry.compile(List.of(
                    definition(LAUNCHER, "paper", 1, "launcher", "cooldown", "charge"),
                    definition(COIN, "gold_nugget", 64, "generic", "value"),
                    definition(TICKET, "paper", 16, "generic", "tier")));
            RimsItemSpikeService ready = new RimsItemSpikeService(registry);
            selfCheckReport = RimsItemRuntimeSelfCheck.run(ready);
            service = ready;
            LOG.info("RFM012 server self-check {}", selfCheckReport);
        });
        ServerPlayerEvents.JOIN.register(player -> {
            ItemStack launcher = service.create(LAUNCHER, Map.of("charge", "3", "cooldown", "20"), 1);
            launcher.set(DataComponents.CUSTOM_NAME, Component.literal("RIMS EMT Launcher [RFM-012 demo]"));
            ItemStack coins = service.create(COIN, Map.of("value", "7"), 3);
            coins.set(DataComponents.CUSTOM_NAME, Component.literal("RIMS Coin x3 [RFM-012 demo]"));
            ItemStack tickets = service.create(TICKET, Map.of("tier", "gold"), 5);
            tickets.set(DataComponents.CUSTOM_NAME, Component.literal("RIMS Ticket x5 [RFM-012 demo]"));
            for (ItemStack demo : List.of(launcher, coins, tickets)) player.getInventory().add(demo);
            player.sendSystemMessage(Component.literal("[RIMS RFM-012] Demo items added (named paper/gold nugget). Hold one and run /rimsitem inspect. Self-check: " + selfCheckReport));
            LOG.info("RFM012 demo kit given to {} ({}); selfCheck={}", player.getName().getString(), player.getUUID(), selfCheckReport);
        });
        LOG.info("RFM012 spike initialized; persistent vanilla CUSTOM_DATA identity, no new registry entry; selfCheck={}", selfCheckReport);
    }

    private int inspect(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        RimsItemIdentification result = service.identify(stack);
        String message;
        if (result instanceof RimsItemIdentification.Valid valid) {
            message = "RFM012 INSPECT VALID id=" + valid.item().id() + " schema=" + valid.item().data().schemaVersion()
                    + " attrs=" + valid.item().data().attributes() + " carrier=" + valid.item().definition().carrier()
                    + " count=" + stack.getCount() + " maxStack=" + stack.getMaxStackSize();
        } else if (result instanceof RimsItemIdentification.Invalid invalid) {
            message = "RFM012 INSPECT INVALID claimed=" + invalid.claimedId().map(RimsItemId::asString).orElse("unknown")
                    + " reason=" + invalid.reason() + " count=" + stack.getCount();
        } else {
            message = "RFM012 INSPECT NOT_RIMS ordinary vanilla or empty item=" + player.getMainHandItem().getItem();
        }
        LOG.info("{} player={}", message, player.getName().getString());
        player.sendSystemMessage(Component.literal(message));
        return 1;
    }

    private static RimsItemDefinition definition(RimsItemId id, String carrier, int maxStack, String behavior, String... attrs) {
        return new RimsItemDefinition(id, Identifier.withDefaultNamespace(carrier), RimsItemData.CURRENT_SCHEMA,
                maxStack, behavior, new TreeSet<>(List.of(attrs)));
    }
}
