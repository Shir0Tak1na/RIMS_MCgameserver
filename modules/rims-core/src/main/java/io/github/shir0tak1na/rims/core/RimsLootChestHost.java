package io.github.shir0tak1na.rims.core;

import io.github.shir0tak1na.rims.api.loot.LootTable;
import io.github.shir0tak1na.rims.games.pubb.loot.PubbLootDistributor;
import io.github.shir0tak1na.rims.games.pubb.loot.PubbLootRecipes;
import io.github.shir0tak1na.rims.services.loot.LootCatalogHost;
import java.util.Objects;
import java.util.Optional;
import java.util.Random;
import java.util.random.RandomGenerator;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Places one PUBB loot container: the world half of the D5 fill.
 *
 * <p>The recipe and the fill model live in {@code games:pubb} and are pure; this class does the two
 * things that need a server - drop a shulker box onto the surface and put the drawn stacks into its
 * inventory. It exists in {@code rims-core} because a game module may only depend on {@code rims-api},
 * and instantiating an item needs the loot modifier applier and the item registry.</p>
 *
 * <h2>Overflow</h2>
 * <p>A container holds 27 stacks. The recipes need 15..19 draws, so overflow is theoretical; if it ever
 * happens the remaining draws are dropped, which is what the vanilla container does and what the
 * maintainer chose.</p>
 */
final class RimsLootChestHost {
    private static final Logger LOGGER = LoggerFactory.getLogger(RimsCore.MOD_ID);

    /** Highest block a container may stand on; the map surface sits far below. */
    private static final int SURFACE_SCAN_TOP = 200;

    /** Lowest block the surface scan reaches; the water surface at 64 is the floor. */
    private static final int SURFACE_SCAN_BOTTOM = PubbLootDistributor.CONTAINER_SLOTS > 0 ? 65 : 65;

    /**
     * One placed container.
     *
     * @param x block x
     * @param y block y
     * @param z block z
     * @param tier the container tier
     * @param filled stacks put into the container
     * @param overflow draws that did not fit and were dropped
     */
    record Placed(int x, int y, int z, String tier, int filled, int overflow) {
        /** {@code tier @ x,y,z filled=N overflow=M}. */
        String describe() {
            return tier + " @ " + x + "," + y + "," + z + " filled=" + filled + " overflow=" + overflow;
        }
    }

    private RimsLootChestHost() {
    }

    /**
     * Places one container at the surface of {@code (x, z)} and fills it.
     *
     * @param server the running server, for the item registry
     * @param catalog the published loot catalogue
     * @param x block x
     * @param z block z
     * @param tier the container tier
     * @param seed the fill seed; the same seed produces the same contents
     * @return the placement, or empty when the arena is not loaded or the box could not be created
     * @throws NullPointerException when an argument is {@code null}
     */
    static Optional<Placed> place(MinecraftServer server, LootCatalogHost catalog, int x, int z,
            PubbLootRecipes.Tier tier, long seed) {
        Objects.requireNonNull(server, "server");
        Objects.requireNonNull(catalog, "catalog");
        Objects.requireNonNull(tier, "tier");
        Optional<ServerLevel> arena = RimsArenaService.arena(server);
        if (arena.isEmpty()) {
            return Optional.empty();
        }
        ServerLevel level = arena.get();
        int surface = surfaceY(level, x, z);
        BlockPos pos = new BlockPos(x, surface + 1, z);
        BlockState box = boxState(tier);
        level.setBlock(pos, box, Block.UPDATE_CLIENTS);
        BlockEntity entity = level.getBlockEntity(pos);
        if (!(entity instanceof ShulkerBoxBlockEntity chest)) {
            return Optional.empty();
        }
        LootTable table = catalog.current().orElse(null);
        RandomGenerator random = new Random(seed);
        PubbLootDistributor.Fill fill = PubbLootDistributor.fill(PubbLootRecipes.of(tier), tier, seed);
        int slot = 0;
        int overflow = 0;
        for (PubbLootDistributor.ItemDraw draw : fill.guaranteed()) {
            if (slot >= PubbLootDistributor.CONTAINER_SLOTS) {
                overflow++;
                continue;
            }
            Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(draw.itemId()));
            if (item == Items.AIR) {
                overflow++;
                continue;
            }
            chest.setItem(slot++, new ItemStack(item, draw.count()));
        }
        for (PubbLootDistributor.PoolDraw draw : fill.rolls()) {
            if (slot >= PubbLootDistributor.CONTAINER_SLOTS) {
                overflow++;
                continue;
            }
            if (table == null) {
                overflow++;
                continue;
            }
            LootTable.DrawResult result;
            try {
                result = table.draw(random, draw.poolId());
            } catch (IllegalArgumentException | IllegalStateException rejected) {
                LOGGER.warn("[RIMS] loot container {}: pool {} failed: {}", tier, draw.poolId(),
                        rejected.getMessage());
                overflow++;
                continue;
            }
            Item item = BuiltInRegistries.ITEM.getValue(Identifier.parse(result.itemId()));
            if (item == Items.AIR) {
                overflow++;
                continue;
            }
            LootModifierApplier.Applied enriched = LootModifierApplier.apply(new ItemStack(item, result.count()),
                    result.modifiers(), server.registryAccess(), random);
            chest.setItem(slot++, enriched.stack());
        }
        chest.setChanged();
        return Optional.of(new Placed(x, pos.getY(), z, tier.name(), slot, overflow));
    }

    /** Highest non-air block in the column, clamped to the scan range. */
    private static int surfaceY(ServerLevel level, int x, int z) {
        for (int y = SURFACE_SCAN_TOP; y > SURFACE_SCAN_BOTTOM; y--) {
            BlockPos probe = new BlockPos(x, y, z);
            if (!level.getBlockState(probe).isAir()) {
                return y;
            }
        }
        return SURFACE_SCAN_BOTTOM;
    }

    /** The dyed box of a tier; the collection is ordered by {@link DyeColor#ordinal()}. */
    private static BlockState boxState(PubbLootRecipes.Tier tier) {
        DyeColor colour = switch (tier) {
            case RARE -> DyeColor.LIGHT_BLUE;
            case EPIC -> DyeColor.PURPLE;
            case LEGENDARY -> DyeColor.ORANGE;
        };
        return Blocks.DYED_SHULKER_BOX.asList().get(colour.ordinal()).defaultBlockState();
    }

}
