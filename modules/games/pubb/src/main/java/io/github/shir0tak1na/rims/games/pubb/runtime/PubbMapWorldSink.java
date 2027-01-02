package io.github.shir0tak1na.rims.games.pubb.runtime;

import io.github.shir0tak1na.rims.games.pubb.map.PubbIndoorPoints;
import io.github.shir0tak1na.rims.games.pubb.map.PubbMapBuild;
import io.github.shir0tak1na.rims.games.pubb.map.PubbMapPlan;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityTypes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;

/**
 * The Minecraft half of {@link PubbMapBuild}: wipe, place, fill, carve and the indoor markers.
 *
 * <h2>Why the world calls live here</h2>
 * <p>The build machine decides what happens and when; this class only does it, on the server thread,
 * inside the tick the machine advanced. Every method is one legacy command: {@code fill ... air} for
 * the wipe and the carve, {@code place template} for a module, {@code fill ... deepslate} plus the
 * four dirt layers for the ground, and {@code summon armor_stand} for an indoor loot point.</p>
 *
 * <h2>Budgets and side effects</h2>
 * <p>One wipe column is 16x16x255 block writes, the legacy "one column per tick" budget; the
 * module fill and the carve are the same order of magnitude and only run once per module. Block
 * writes use {@link Block#UPDATE_CLIENTS} - clients see the change, no neighbour cascade fires - which
 * is the flag the arena platform and the v0 placer already use.</p>
 */
public final class PubbMapWorldSink implements PubbMapBuild.Sink {
    /** Edge of one module in blocks. */
    private static final int MODULE_EDGE = PubbMapPlan.CELL;

    private final ServerLevel arena;

    /**
     * Binds the sink to the arena level of the current server run.
     *
     * @param arena the loaded {@code rims:arena} level
     * @throws NullPointerException when {@code arena} is {@code null}
     */
    public PubbMapWorldSink(ServerLevel arena) {
        this.arena = java.util.Objects.requireNonNull(arena, "arena");
    }

    @Override
    public boolean clearColumn(int column, int x1, int z1, int x2, int z2) {
        return fill(x1, PubbMapBuild.CLEAR_Y_MIN, z1, x2, PubbMapBuild.CLEAR_Y_MAX, z2,
                Blocks.AIR.defaultBlockState());
    }

    @Override
    public boolean placeSlot(PubbMapPlan.Slot slot) {
        MinecraftServer server = arena.getServer();
        if (server == null) {
            return false;
        }
        StructureTemplateManager templates = server.getStructureTemplateManager();
        Optional<StructureTemplate> template = templates.get(Identifier.parse(slot.templateId()));
        if (template.isEmpty()) {
            return false;
        }
        BlockPos origin = new BlockPos(slot.x(), slot.y(), slot.z());
        StructurePlaceSettings settings = new StructurePlaceSettings()
                .setRotation(rotationOf(slot.rotation()));
        return template.get().placeInWorld(arena, origin, origin, settings,
                RandomSource.create(slot.index()), Block.UPDATE_CLIENTS);
    }

    @Override
    public boolean fillModule(PubbMapPlan.Slot slot) {
        int top = slot.y() - 1;
        if (top < PubbMapBuild.FILL_FROM_Y) {
            // The module bottom sits at or below the fill floor: nothing to fill, not a failure.
            return true;
        }
        int x2 = slot.x() + MODULE_EDGE - 1;
        int z2 = slot.z() + MODULE_EDGE - 1;
        boolean deepslate = fill(slot.x(), PubbMapBuild.FILL_FROM_Y, slot.z(), x2, top, z2,
                Blocks.DEEPSLATE.defaultBlockState());
        int dirtFrom = Math.max(PubbMapBuild.FILL_FROM_Y, slot.y() - PubbMapBuild.FILL_TOP_LAYERS);
        boolean dirt = fill(slot.x(), dirtFrom, slot.z(), x2, top, z2, Blocks.DIRT.defaultBlockState());
        return deepslate && dirt;
    }

    @Override
    public boolean carve(PubbMapPlan.Slot slot) {
        return fill(slot.x(), PubbMapBuild.CARVE_Y_MIN, slot.z(),
                slot.x() + MODULE_EDGE - 1, PubbMapBuild.CARVE_Y_MAX, slot.z() + MODULE_EDGE - 1,
                Blocks.AIR.defaultBlockState());
    }

    @Override
    public void spawnIndoorPoints(PubbMapPlan.Slot slot, List<PubbIndoorPoints.Point> points) {
        for (PubbIndoorPoints.Point point : points) {
            // 26.x moved the entity constants to EntityTypes; the instance still creates the entity.
            ArmorStand marker = EntityTypes.ARMOR_STAND.create(arena, EntitySpawnReason.COMMAND);
            if (marker == null) {
                continue;
            }
            marker.setPos(slot.x() + point.dx() + 0.5D, slot.y() + point.dy(),
                    slot.z() + point.dz() + 0.5D);
            marker.setInvisible(true);
            marker.setNoGravity(true);
            marker.setNoBasePlate(true);
            marker.addTag("loot_indoor");
            marker.addTag("loot_point");
            arena.addFreshEntity(marker);
        }
    }

    /** The plan rotation as the Minecraft rotation the placer expects. */
    private static Rotation rotationOf(PubbMapPlan.Rotation rotation) {
        return switch (rotation) {
            case NONE -> Rotation.NONE;
            case CLOCKWISE_90 -> Rotation.CLOCKWISE_90;
            case HALF_180 -> Rotation.CLOCKWISE_180;
            case COUNTERCLOCKWISE_90 -> Rotation.COUNTERCLOCKWISE_90;
        };
    }

    /** One inclusive block box, written with client updates only. */
    private boolean fill(int x1, int y1, int z1, int x2, int y2, int z2, BlockState state) {
        BlockPos.betweenClosed(x1, y1, z1, x2, y2, z2)
                .forEach(pos -> arena.setBlock(pos, state, Block.UPDATE_CLIENTS));
        return true;
    }
}
