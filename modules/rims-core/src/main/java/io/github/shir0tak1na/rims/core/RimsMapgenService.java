package io.github.shir0tak1na.rims.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * {@code mapgen v0}: place the four legacy colour templates into {@code rims:arena} in one pass.
 *
 * <h2>What this slice does</h2>
 * <p>The legacy datapack spread its map over 25 asynchronous steps and carved and filled the terrain
 * between them. This slice is the first cut of neither: it asks the server's
 * {@link StructureTemplateManager} for {@code rims:blue}, {@code rims:green}, {@code rims:red} and
 * {@code rims:yellow} - the frozen {@code _legacy/world_pubb_structure/*.nbt} files, byte-identical,
 * shipped under {@code data/rims/structure/} - and drops each of them at the fixed
 * {@link RimsMapgenLayout} slot with {@code StructureTemplate#placeInWorld}. No tick chain, no
 * carve/fill module: one synchronous pass, one report.</p>
 *
 * <h2>Verified 26.4.1 signatures</h2>
 * <p>Checked with {@code javap} against the 26.4.1 merged Minecraft JAR rather than assumed:</p>
 * <ul>
 *   <li>{@code MinecraftServer#getStructureTemplateManager()} returns the manager; the pre-1.21.9
 *       name {@code getStructureManager} no longer exists. {@code ServerLevel} exposes the same
 *       manager, which is the fallback for a level whose server is already gone.</li>
 *   <li>{@code StructureTemplateManager#get(net.minecraft.resources.Identifier)} returns an
 *       {@code Optional<StructureTemplate>}; {@code ResourceLocation} itself is called
 *       {@code Identifier} in this version.</li>
 *   <li>{@code StructureTemplate#placeInWorld(ServerLevelAccessor level, BlockPos pos, BlockPos
 *       pivot, StructurePlaceSettings settings, RandomSource random, int flags)} - {@code pos} is
 *       the template origin and {@code pivot} the rotation pivot; with no rotation the two are the
 *       same position, so both arguments receive the slot origin.</li>
 *   <li>{@code StructureTemplate#getSize()} returns a {@link Vec3i}.</li>
 * </ul>
 *
 * <h2>Idempotency</h2>
 * <p>{@link #build(ServerLevel)} is idempotent per server process: the first call places the four
 * templates and remembers its {@link BuildReport}, every later call logs one warning and returns that
 * same report without touching the world again. This keeps a repeated {@code /pubbgame build} from
 * rewriting 300 blocks for nothing, and it keeps {@code mapgen=built @tick=<n>} stable in
 * {@code /pubbgame status}. {@link #rebuild(ServerLevel)} is the explicit escape hatch: it places
 * again and replaces the remembered report. {@link #forgetLastBuild()} runs from
 * {@code SERVER_STARTED} so a new server run starts as {@code mapgen=idle} again.</p>
 *
 * <h2>Failure policy</h2>
 * <p>Neither a missing template nor a failed placement throws: each slot becomes one failed
 * {@link BuildReport.Placement}, the remaining slots are still attempted, and the command reports the
 * ids that did not land. A round is never cancelled by map generation.</p>
 *
 * <h2>Threading</h2>
 * <p>Every method runs on the server thread: {@link #build(ServerLevel)} is called from the
 * {@code /pubbgame build} handler.</p>
 */
final class RimsMapgenService {
    private static final Logger LOGGER = LoggerFactory.getLogger(RimsCore.MOD_ID);

    /**
     * Fixed seed of every placement pass, so the same template lands identically on every build.
     *
     * <p>{@code StructurePlaceSettings#getRandom} is only consumed by structure processors and palette
     * weighting; the shipped templates use neither, but pinning the seed keeps a future template from
     * making mapgen non-reproducible.</p>
     */
    private static final long PLACEMENT_SEED = 0L;

    /**
     * Block flags of one placement: clients receive the new states, no neighbour cascade is fired.
     *
     * <p>Same shape as the platform writes in {@link RimsArenaService}; a structure pass must not
     * trigger 300 block updates across the arena.</p>
     */
    private static final int PLACEMENT_FLAGS = Block.UPDATE_CLIENTS;

    /** Result of the most recent pass; {@code null} before the first build of this server run. */
    private static BuildReport lastBuild;

    private RimsMapgenService() {
    }

    /**
     * Places the four colour templates into the arena, or returns the report of the pass that already
     * did.
     *
     * <p>Idempotent: a second call for the same server process logs the already-built warning and
     * returns the remembered report without writing a single block. Use
     * {@link #rebuild(ServerLevel)} to place again on purpose.</p>
     *
     * @param arena the loaded arena level
     * @return the pass that produced the current world state, never {@code null}
     */
    static BuildReport build(ServerLevel arena) {
        if (lastBuild != null) {
            LOGGER.warn("[RIMS] mapgen v0 already built at tick {}: {} of {} templates are already in the arena, returning that report (use rebuild to place again)", lastBuild.tick(), lastBuild.placedCount(), lastBuild.requested());
            return lastBuild;
        }
        return placeAll(arena);
    }

    /**
     * Places the four colour templates regardless of a previous pass, replacing the remembered report.
     *
     * <p>The forced counterpart of {@link #build(ServerLevel)}: same work, no idempotency check.</p>
     *
     * @param arena the loaded arena level
     * @return the report of this pass, never {@code null}
     */
    static BuildReport rebuild(ServerLevel arena) {
        return placeAll(arena);
    }

    /** The most recent pass of this server run, empty until the first {@link #build(ServerLevel)}. */
    static Optional<BuildReport> lastBuild() {
        return Optional.ofNullable(lastBuild);
    }

    /** Forgets the previous server run's pass; called from {@code SERVER_STARTED}. */
    static void forgetLastBuild() {
        lastBuild = null;
    }

    /**
     * One full pass over {@link RimsMapgenLayout#slots()}, reporting a tick, every slot and the totals.
     *
     * @param arena the loaded arena level
     * @return the report of this pass; it also becomes {@link #lastBuild()}
     */
    private static BuildReport placeAll(ServerLevel arena) {
        MinecraftServer server = arena.getServer();
        long tick = server == null ? 0L : server.getTickCount();
        StructureTemplateManager manager = structureManager(arena);
        List<BuildReport.Placement> placements = new ArrayList<>(RimsMapgenLayout.slots().size());
        for (RimsMapgenLayout.Slot slot : RimsMapgenLayout.slots()) {
            placements.add(place(arena, manager, slot));
        }
        BuildReport report = new BuildReport(tick, placements);
        lastBuild = report;
        LOGGER.info("[RIMS] mapgen v0 at tick {}: placed={}/{} blocks={} at y={}", tick,
                report.placedCount(), report.requested(), report.blocksTotal(),
                RimsMapgenLayout.PLACEMENT_Y);
        for (BuildReport.Placement placement : report.placements()) {
            LOGGER.info("[RIMS] mapgen v0 slot: {}", placement.describe());
        }
        if (!report.allPlaced()) {
            LOGGER.warn("[RIMS] mapgen v0 incomplete: {} template(s) did not land: {}",
                    report.failedCount(), report.failedTemplateIds());
        }
        return report;
    }

    /**
     * Resolves the manager that owns {@code data/rims/structure/}.
     *
     * @param arena the level being edited
     * @return the server's manager, or the level's own one when the server is already shutting down
     */
    private static StructureTemplateManager structureManager(ServerLevel arena) {
        MinecraftServer server = arena.getServer();
        return server == null ? arena.getStructureTemplateManager() : server.getStructureTemplateManager();
    }

    /**
     * Places one slot and turns every non-fatal problem into a failed placement instead of an exception.
     *
     * @param arena the level being edited
     * @param manager the structure manager to resolve the template from
     * @param slot the colour, origin and id to place
     * @return what this slot did, never {@code null}
     */
    private static BuildReport.Placement place(ServerLevel arena, StructureTemplateManager manager,
            RimsMapgenLayout.Slot slot) {
        BlockPos origin = new BlockPos(slot.x(), slot.y(), slot.z());
        Optional<StructureTemplate> found = manager.get(Identifier.parse(slot.templateId()));
        if (found.isEmpty()) {
            LOGGER.warn("[RIMS] mapgen v0: template {} is missing from the server; {} left untouched",
                    slot.templateId(), origin.toShortString());
            return new BuildReport.Placement(slot.templateId(), 0, 0, 0, slot.x(), slot.y(), slot.z(),
                    "template missing");
        }
        StructureTemplate template = found.get();
        Vec3i size = template.getSize();
        try {
            StructurePlaceSettings settings = new StructurePlaceSettings();
            boolean placed = template.placeInWorld(arena, origin, origin, settings,
                    RandomSource.create(PLACEMENT_SEED), PLACEMENT_FLAGS);
            if (!placed) {
                LOGGER.warn("[RIMS] mapgen v0: {} refused placement at {}", slot.templateId(),
                        origin.toShortString());
                return new BuildReport.Placement(slot.templateId(), size.getX(), size.getY(),
                        size.getZ(), slot.x(), slot.y(), slot.z(), "placement refused");
            }
            return new BuildReport.Placement(slot.templateId(), size.getX(), size.getY(),
                    size.getZ(), slot.x(), slot.y(), slot.z(), null);
        } catch (RuntimeException failed) {
            // One broken template must not take the other three down with it.
            LOGGER.warn("[RIMS] mapgen v0: {} threw at {}: {}", slot.templateId(),
                    origin.toShortString(), failed.toString());
            return new BuildReport.Placement(slot.templateId(), size.getX(), size.getY(),
                    size.getZ(), slot.x(), slot.y(), slot.z(), "placement threw: " + failed);
        }
    }
}
