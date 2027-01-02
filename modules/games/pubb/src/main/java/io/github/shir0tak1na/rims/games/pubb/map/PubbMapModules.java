package io.github.shir0tak1na.rims.games.pubb.map;

import java.util.List;
import java.util.Objects;

/**
 * The map module registry of the legacy datapack, transcribed once.
 *
 * <h2>Source</h2>
 * <p>{@code main:data/pubb/function/mapgen/modules.mcfunction}: 31 {@code modules append value} rows with
 * {@code id}, {@code tpl}, {@code y}(bottom face), {@code w}(weight), optional {@code indoor} function and
 * optional {@code pit}. The list order is the registration order and therefore the order the weighted
 * scan walks; changing it changes which module a given roll lands on, so it is data, not cosmetics.</p>
 *
 * <p>The legacy registry also documents per-module {@code dy} and a global {@code mg_dy}; the shipped
 * rows use neither (every comment says the calibration is already folded into {@code y}), so this
 * transcription leaves them out. Adding them later means adding a field, not re-tuning the weights.</p>
 *
 * <p>Stitched groups (swamp / glacier / desert 2x2, mangrove 2x1) must keep one shared {@code y}; that
 * is why the values repeat verbatim instead of being derived.</p>
 *
 * <p>Pure Java: no Minecraft type is imported.</p>
 */
public final class PubbMapModules {
    /**
     * One placeable map module.
     *
     * @param id registry id, for logs and diagnostics
     * @param templateId structure template id, for example {@code pubb:endfield}
     * @param baseY bottom face of the template, in world blocks
     * @param weight positive selection weight; probability = weight / total
     * @param indoorFunction legacy indoor loot-point function, {@code null} when the module has none
     * @param pit whether the module needs the endfield-style underground carve
     */
    public record Module(String id, String templateId, int baseY, int weight, String indoorFunction,
            boolean pit) {
        public Module {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(templateId, "templateId");
            if (id.isBlank() || templateId.isBlank()) {
                throw new IllegalArgumentException("a module needs a non-blank id and template id");
            }
            if (weight <= 0) {
                throw new IllegalArgumentException("module " + id + " has a non-positive weight: " + weight);
            }
        }
    }

    private PubbMapModules() {
    }

    /**
     * The 31 modules of the legacy registry, in registration order.
     *
     * @return the modules, never {@code null} and never empty
     */
    public static List<Module> legacy() {
        return List.of(
            new Module("endfield", "pubb:endfield", 98, 50, "pubb:mapgen/indoor/endfield", true),
            new Module("volcano", "pubb:volcano", 102, 50, null, false),
            new Module("iceground", "pubb:iceground", 86, 50, "pubb:mapgen/indoor/iceground", false),
            new Module("pond", "pubb:pond", 101, 125, "pubb:mapgen/indoor/pond", false),
            new Module("mountain", "pubb:mountain", 102, 125, "pubb:mapgen/indoor/mountain", false),
            new Module("jungle", "pubb:jungle", 102, 125, "pubb:mapgen/indoor/jungle", false),
            new Module("snowdin", "pubb:snowdin", 103, 125, "pubb:mapgen/indoor/snowdin", false),
            new Module("kindom", "pubb:kindom", 104, 175, "pubb:mapgen/indoor/kindom", false),
            new Module("sand", "pubb:sand", 102, 175, "pubb:mapgen/indoor/sand", false),
            new Module("dragon", "pubb:dragon", 101, 25, null, false),
            new Module("ocean", "pubb:ocean", 83, 63, null, false),
            new Module("cherry", "pubb:cherry", 72, 125, null, false),
            new Module("spruce", "pubb:spruce", 86, 125, null, false),
            new Module("white", "pubb:white", 74, 75, null, false),
            new Module("stoneshore1", "pubb:stoneshore1", 97, 38, null, false),
            new Module("mushroom", "pubb:mushroom", 68, 94, null, false),
            new Module("swampld", "pubb:swampld", 70, 75, null, false),
            new Module("swamprd", "pubb:swamprd", 70, 75, null, false),
            new Module("swamplu", "pubb:swamplu", 70, 75, null, false),
            new Module("swampru", "pubb:swampru", 70, 75, null, false),
            new Module("glacierld", "pubb:glacierld", 83, 31, null, false),
            new Module("glacierlu", "pubb:glacierlu", 83, 31, null, false),
            new Module("glacierrd", "pubb:glacierrd", 83, 31, null, false),
            new Module("glacierru", "pubb:glacierru", 83, 31, null, false),
            new Module("mangrovelt", "pubb:mangrovelt", 79, 31, null, false),
            new Module("mangrovert", "pubb:mangrovert", 79, 31, null, false),
            new Module("desertld", "pubb:desertld", 68, 88, null, false),
            new Module("desertlu", "pubb:desertlu", 68, 88, null, false),
            new Module("desertrd", "pubb:desertrd", 68, 88, null, false),
            new Module("desertru", "pubb:desertru", 68, 88, null, false),
            new Module("brich", "pubb:brich", 74, 94, null, false)
        );
    }

    /**
     * Summed weight of a registry; the denominator of every selection probability.
     *
     * @param modules the modules to sum
     * @return the total weight, positive for any non-empty registry
     * @throws NullPointerException when {@code modules} is {@code null}
     */
    public static int totalWeight(List<Module> modules) {
        Objects.requireNonNull(modules, "modules");
        int total = 0;
        for (Module module : modules) {
            total = Math.addExact(total, module.weight());
        }
        return total;
    }
}
