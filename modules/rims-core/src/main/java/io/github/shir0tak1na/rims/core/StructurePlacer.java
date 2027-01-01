package io.github.shir0tak1na.rims.core;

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

/**
 * Production {@link TemplateSource}: the server's structure template manager, placed into one arena.
 *
 * <p>This class exists to keep every Minecraft call of {@code mapgen v0} in one place, behind the
 * pure-Java seam that {@link MapgenPass} drives. The manager is resolved per slot and
 * <em>inside</em> {@link #load(String)}, so a manager that throws is a {@link SlotOutcome.Stage#RESOLVE}
 * failure of that one slot instead of an exception that escapes the pass.</p>
 *
 * <h2>Verified 26.4.1 signatures</h2>
 * <ul>
 *   <li>{@code MinecraftServer#getStructureTemplateManager()} returns the manager;
 *       {@code ServerLevel} exposes the same manager, which is the fallback for a level whose
 *       server is already gone.</li>
 *   <li>{@code StructureTemplateManager#get(net.minecraft.resources.Identifier)} returns an
 *       {@code Optional<StructureTemplate>}.</li>
 *   <li>{@code StructureTemplate#getSize()} returns a {@link Vec3i}.</li>
 *   <li>{@code StructureTemplate#placeInWorld(ServerLevelAccessor level, BlockPos pos, BlockPos
 *       pivot, StructurePlaceSettings settings, RandomSource random, int flags)} - {@code pos} is
 *       the template origin and {@code pivot} the rotation pivot; with no rotation the two are the
 *       same position.</li>
 * </ul>
 */
final class StructurePlacer implements TemplateSource {
    /**
     * Fixed seed of every placement pass, so the same template lands identically on every build.
     *
     * <p>{@code StructurePlaceSettings#getRandom} is only consumed by structure processors and
     * palette weighting; the shipped templates use neither, but pinning the seed keeps a future
     * template from making mapgen non-reproducible.</p>
     */
    private static final long PLACEMENT_SEED = 0L;

    /**
     * Block flags of one placement: clients receive the new states, no neighbour cascade is fired.
     *
     * <p>Same shape as the platform writes in {@link RimsArenaService}; a structure pass must not
     * trigger 300 block updates across the arena.</p>
     */
    private static final int PLACEMENT_FLAGS = Block.UPDATE_CLIENTS;

    private final ServerLevel arena;

    private StructurePlacer(ServerLevel arena) {
        this.arena = arena;
    }

    /**
     * The source that places templates into {@code arena}.
     *
     * @param arena the loaded arena level
     * @return a source bound to that level, never {@code null}
     */
    static TemplateSource forArena(ServerLevel arena) {
        return new StructurePlacer(arena);
    }

    @Override
    public Optional<LoadedTemplate> load(String templateId) {
        // Identifier.parse and the manager lookup both belong to RESOLVE: a bad id or a broken
        // manager is that slot's failure, not the pass's.
        return manager().get(Identifier.parse(templateId))
                .map(template -> new BoundTemplate(arena, template));
    }

    /**
     * Resolves the manager that owns {@code data/rims/structure/}.
     *
     * @return the server's manager, or the level's own one when the server is already shutting down
     */
    private StructureTemplateManager manager() {
        MinecraftServer server = arena.getServer();
        return server == null ? arena.getStructureTemplateManager() : server.getStructureTemplateManager();
    }

    /** One loaded template bound to the arena it will be placed in. */
    private static final class BoundTemplate implements LoadedTemplate {
        private final ServerLevel arena;
        private final StructureTemplate template;

        private BoundTemplate(ServerLevel arena, StructureTemplate template) {
            this.arena = arena;
            this.template = template;
        }

        @Override
        public TemplateSize size() {
            Vec3i size = template.getSize();
            return new TemplateSize(size.getX(), size.getY(), size.getZ());
        }

        @Override
        public boolean place(int x, int y, int z) {
            BlockPos origin = new BlockPos(x, y, z);
            StructurePlaceSettings settings = new StructurePlaceSettings();
            return template.placeInWorld(arena, origin, origin, settings,
                    RandomSource.create(PLACEMENT_SEED), PLACEMENT_FLAGS);
        }
    }
}
