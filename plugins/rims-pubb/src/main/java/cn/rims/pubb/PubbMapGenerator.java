package cn.rims.pubb;

import cn.rims.core.structure.StructureService;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Consumer;

/**
 * PUBB 240x240（5x5 网格，每格 48x48）分 tick 地形生成器。
 * 完整内置全部 31 个地形模块与精确 Y 轴基准校准、抽取权重。
 */
public final class PubbMapGenerator {
    public static final String WORLD_NAME = "pubb_arena";
    public static final int GRID_COUNT = 5;
    public static final int CELL_SIZE = 48;
    public static final int ORIGIN_X = -120;
    public static final int ORIGIN_Z = -120;

    public record ModuleDef(String id, int baseY, int weight) {}

    public static final List<ModuleDef> MODULES = List.of(
        new ModuleDef("endfield", 98, 50),
        new ModuleDef("volcano", 102, 50),
        new ModuleDef("iceground", 86, 50),
        new ModuleDef("pond", 101, 125),
        new ModuleDef("mountain", 102, 125),
        new ModuleDef("jungle", 102, 125),
        new ModuleDef("snowdin", 103, 125),
        new ModuleDef("kindom", 104, 175),
        new ModuleDef("sand", 102, 175),
        new ModuleDef("dragon", 101, 25),
        new ModuleDef("ocean", 83, 63),
        new ModuleDef("cherry", 72, 125),
        new ModuleDef("spruce", 86, 125),
        new ModuleDef("white", 74, 75),
        new ModuleDef("stoneshore1", 97, 38),
        new ModuleDef("mushroom", 68, 94),
        new ModuleDef("swampld", 70, 75),
        new ModuleDef("swamprd", 70, 75),
        new ModuleDef("swamplu", 70, 75),
        new ModuleDef("swampru", 70, 75),
        new ModuleDef("glacierld", 83, 31),
        new ModuleDef("glacierlu", 83, 31),
        new ModuleDef("glacierrd", 83, 31),
        new ModuleDef("glacierru", 83, 31),
        new ModuleDef("mangrovelt", 79, 31),
        new ModuleDef("mangrovert", 79, 31),
        new ModuleDef("desertld", 68, 88),
        new ModuleDef("desertlu", 68, 88),
        new ModuleDef("desertrd", 68, 88),
        new ModuleDef("desertru", 68, 88),
        new ModuleDef("brich", 74, 94)
    );

    private static final int TOTAL_WEIGHT = MODULES.stream().mapToInt(ModuleDef::weight).sum();

    private final PubbPlugin plugin;
    private final StructureService structures;
    private final AtomicInteger generationToken = new AtomicInteger(0);
    private BukkitTask activeTask;
    private int placedCount = 0;
    private int failedCount = 0;
    private boolean ready = false;

    public PubbMapGenerator(PubbPlugin plugin, StructureService structures) {
        this.plugin = plugin;
        this.structures = structures;
    }

    public boolean isReady() { return ready; }
    public int placedCount() { return placedCount; }
    public int failedCount() { return failedCount; }

    public void cancel() {
        generationToken.incrementAndGet();
        if (activeTask != null) {
            activeTask.cancel();
            activeTask = null;
        }
    }

    /**
     * 异步分 tick 铺设 5x5 = 25 个 48x48 地形模块（每 2 tick 铺 1 格，约 2.5 秒完成且不卡服）。
     */
    public void generateAsync(World world, Consumer<Boolean> onComplete) {
        cancel();
        int myToken = generationToken.incrementAndGet();
        this.placedCount = 0;
        this.failedCount = 0;
        this.ready = false;

        // 清理场地非玩家实体
        for (Entity e : world.getEntities()) {
            if (!(e instanceof Player)) {
                e.remove();
            }
        }

        final int totalCells = GRID_COUNT * GRID_COUNT;
        final int[] index = {0};

        this.activeTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (generationToken.get() != myToken) {
                cancel();
                return;
            }
            if (index[0] >= totalCells) {
                activeTask.cancel();
                activeTask = null;
                this.ready = (failedCount == 0 && placedCount == totalCells);
                onComplete.accept(this.ready);
                return;
            }

            int cell = index[0]++;
            int gx = cell % GRID_COUNT;
            int gz = cell / GRID_COUNT;
            int worldX = ORIGIN_X + gx * CELL_SIZE;
            int worldZ = ORIGIN_Z + gz * CELL_SIZE;

            ModuleDef mod = pickWeighted();
            boolean ok = structures.place(plugin, "structures/" + mod.id() + ".nbt", new Location(world, worldX, mod.baseY(), worldZ));
            if (ok) {
                placedCount++;
            } else {
                // 兜底铺一层草方块，避免出现虚空洞
                for (int x = worldX; x < worldX + CELL_SIZE; x++) {
                    for (int z = worldZ; z < worldZ + CELL_SIZE; z++) {
                        world.getBlockAt(x, 107, z).setType(Material.GRASS_BLOCK, false);
                    }
                }
                failedCount++;
            }
        }, 1L, 2L);
    }

    private static ModuleDef pickWeighted() {
        int roll = ThreadLocalRandom.current().nextInt(TOTAL_WEIGHT);
        int acc = 0;
        for (ModuleDef m : MODULES) {
            acc += m.weight();
            if (roll < acc) return m;
        }
        return MODULES.getLast();
    }
}
