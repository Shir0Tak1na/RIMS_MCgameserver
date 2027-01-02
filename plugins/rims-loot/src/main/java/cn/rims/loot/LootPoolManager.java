package cn.rims.loot;

import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.inventory.ItemStack;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 命名战利品池管理器（pools.yml）：
 * 管理 artifacts / pubb_rare / pubb_epic / pubb_legendary / pubb_carepackage / opencase_* 等战利品池。
 */
public final class LootPoolManager {
    public static final class PoolEntry {
        public final String itemId;
        public double weight;
        public int minAmount;
        public int maxAmount;
        public boolean enabled;

        public PoolEntry(String itemId, double weight, int minAmount, int maxAmount, boolean enabled) {
            this.itemId = itemId;
            this.weight = weight;
            this.minAmount = Math.max(1, minAmount);
            this.maxAmount = Math.max(this.minAmount, maxAmount);
            this.enabled = enabled;
        }
    }

    private final RimsLootPlugin plugin;
    private final RimsArtifactRegistry registry;
    private final File poolsFile;
    private final Map<String, List<PoolEntry>> pools = new LinkedHashMap<>();

    public LootPoolManager(RimsLootPlugin plugin, RimsArtifactRegistry registry) {
        this.plugin = plugin;
        this.registry = registry;
        this.poolsFile = new File(plugin.getDataFolder(), "pools.yml");
        load();
    }

    public Set<String> poolIds() {
        return Set.copyOf(pools.keySet());
    }

    public List<PoolEntry> entries(String poolId) {
        return pools.getOrDefault(poolId.toLowerCase(Locale.ROOT), List.of());
    }

    public ItemStack roll(String poolId) {
        List<PoolEntry> list = pools.get(poolId.toLowerCase(Locale.ROOT));
        if (list == null || list.isEmpty()) return null;

        List<PoolEntry> active = list.stream().filter(e -> e.enabled && e.weight > 0).toList();
        if (active.isEmpty()) return null;

        double total = 0.0;
        for (PoolEntry e : active) total += e.weight;
        double r = ThreadLocalRandom.current().nextDouble(total);
        double acc = 0.0;
        PoolEntry picked = active.getLast();
        for (PoolEntry e : active) {
            acc += e.weight;
            if (r <= acc) {
                picked = e;
                break;
            }
        }
        ItemStack stack = registry.create(picked.itemId);
        if (stack == null) return null;
        int amt = picked.minAmount == picked.maxAmount
            ? picked.minAmount
            : ThreadLocalRandom.current().nextInt(picked.minAmount, picked.maxAmount + 1);
        stack.setAmount(Math.min(amt, stack.getMaxStackSize()));
        return stack;
    }

    public void addOrUpdateEntry(String poolId, String itemId, double weight, int minAmt, int maxAmt) {
        String pKey = poolId.toLowerCase(Locale.ROOT);
        String iKey = itemId.toLowerCase(Locale.ROOT);
        List<PoolEntry> list = pools.computeIfAbsent(pKey, k -> new ArrayList<>());
        for (PoolEntry e : list) {
            if (e.itemId.equals(iKey)) {
                e.weight = weight;
                e.minAmount = Math.max(1, minAmt);
                e.maxAmount = Math.max(e.minAmount, maxAmt);
                e.enabled = true;
                save();
                return;
            }
        }
        list.add(new PoolEntry(iKey, weight, minAmt, maxAmt, true));
        save();
    }

    public boolean removeEntry(String poolId, String itemId) {
        List<PoolEntry> list = pools.get(poolId.toLowerCase(Locale.ROOT));
        if (list == null) return false;
        boolean ok = list.removeIf(e -> e.itemId.equalsIgnoreCase(itemId));
        if (ok) save();
        return ok;
    }

    public void load() {
        pools.clear();
        if (!poolsFile.exists()) {
            seedDefaults();
            save();
            return;
        }
        YamlConfiguration yml = YamlConfiguration.loadConfiguration(poolsFile);
        for (String poolKey : yml.getKeys(false)) {
            ConfigurationSection sec = yml.getConfigurationSection(poolKey);
            if (sec == null) continue;
            List<PoolEntry> list = new ArrayList<>();
            for (String itemKey : sec.getKeys(false)) {
                double w = sec.getDouble(itemKey + ".weight", 1.0);
                int min = sec.getInt(itemKey + ".min", 1);
                int max = sec.getInt(itemKey + ".max", min);
                boolean en = sec.getBoolean(itemKey + ".enabled", true);
                list.add(new PoolEntry(itemKey.toLowerCase(Locale.ROOT), w, min, max, en));
            }
            pools.put(poolKey.toLowerCase(Locale.ROOT), list);
        }
        if (pools.isEmpty()) {
            seedDefaults();
            save();
        }
    }

    public void save() {
        YamlConfiguration yml = new YamlConfiguration();
        for (var e : pools.entrySet()) {
            for (PoolEntry entry : e.getValue()) {
                String base = e.getKey() + "." + entry.itemId;
                yml.set(base + ".weight", entry.weight);
                yml.set(base + ".min", entry.minAmount);
                yml.set(base + ".max", entry.maxAmount);
                yml.set(base + ".enabled", entry.enabled);
            }
        }
        try {
            plugin.getDataFolder().mkdirs();
            yml.save(poolsFile);
        } catch (IOException ex) {
            plugin.getLogger().warning("保存 pools.yml 失败: " + ex.getMessage());
        }
    }

    private void seedDefaults() {
        // 全量神器池
        List<PoolEntry> allArtifacts = new ArrayList<>();
        for (String id : registry.orderedIds()) {
            int maxAmt = (id.equals("wall_brick") || id.equals("paving_egg")) ? 3 : 1;
            allArtifacts.add(new PoolEntry(id, 1.0, 1, maxAmt, true));
        }
        pools.put("artifacts", allArtifacts);

        // PUBB 四档神器池
        pools.put("pubb_rare", new ArrayList<>(List.of(
            new PoolEntry("wall_brick", 3.0, 2, 4, true),
            new PoolEntry("paving_egg", 2.5, 2, 4, true),
            new PoolEntry("rescue_platform", 2.0, 1, 2, true),
            new PoolEntry("grow_mushroom", 1.5, 1, 1, true),
            new PoolEntry("shrink_mushroom", 1.5, 1, 1, true),
            new PoolEntry("owl", 1.0, 1, 1, true),
            new PoolEntry("waterstrider", 1.0, 1, 1, true),
            new PoolEntry("shell", 1.0, 1, 1, true)
        )));

        pools.put("pubb_epic", new ArrayList<>(List.of(
            new PoolEntry("shadowstep", 2.0, 1, 1, true),
            new PoolEntry("bounce", 2.0, 1, 1, true),
            new PoolEntry("crowbar", 2.0, 1, 1, true),
            new PoolEntry("reach", 1.8, 1, 1, true),
            new PoolEntry("got_to_go", 1.8, 1, 1, true),
            new PoolEntry("c4", 1.5, 1, 2, true),
            new PoolEntry("bulwark", 1.5, 1, 1, true),
            new PoolEntry("gnome", 1.2, 1, 1, true),
            new PoolEntry("titan", 1.2, 1, 1, true)
        )));

        pools.put("pubb_legendary", new ArrayList<>(List.of(
            new PoolEntry("repeater_crossbow", 2.0, 1, 1, true),
            new PoolEntry("ssg_8000", 2.0, 1, 1, true),
            new PoolEntry("blink", 1.8, 1, 1, true),
            new PoolEntry("piercer", 1.8, 1, 1, true),
            new PoolEntry("kevlar", 1.5, 1, 1, true),
            new PoolEntry("thorns", 1.5, 1, 1, true),
            new PoolEntry("windcloak", 1.2, 1, 1, true),
            new PoolEntry("ingot_sword", 1.5, 1, 1, true)
        )));

        pools.put("pubb_carepackage", new ArrayList<>(List.of(
            new PoolEntry("repeater_crossbow", 2.5, 1, 1, true),
            new PoolEntry("ssg_8000", 2.5, 1, 1, true),
            new PoolEntry("skyfall", 2.0, 1, 1, true),
            new PoolEntry("kill_at_once", 1.2, 1, 1, true),
            new PoolEntry("not_today", 2.0, 1, 1, true),
            new PoolEntry("kevlar", 1.8, 1, 1, true),
            new PoolEntry("ingot_sword", 1.8, 1, 1, true),
            new PoolEntry("blink", 1.5, 1, 1, true)
        )));

        // Opencase 盲盒池
        pools.put("opencase_poor", new ArrayList<>(List.of(
            new PoolEntry("wall_brick", 3.0, 1, 3, true),
            new PoolEntry("paving_egg", 2.0, 1, 2, true),
            new PoolEntry("shrink_mushroom", 1.5, 1, 1, true)
        )));
        pools.put("opencase_medium", new ArrayList<>(List.of(
            new PoolEntry("shadowstep", 2.0, 1, 1, true),
            new PoolEntry("crowbar", 2.0, 1, 1, true),
            new PoolEntry("reach", 1.5, 1, 1, true),
            new PoolEntry("got_to_go", 1.5, 1, 1, true)
        )));
        pools.put("opencase_rich", new ArrayList<>(List.of(
            new PoolEntry("repeater_crossbow", 2.0, 1, 1, true),
            new PoolEntry("ssg_8000", 2.0, 1, 1, true),
            new PoolEntry("skyfall", 1.5, 1, 1, true),
            new PoolEntry("blink", 1.5, 1, 1, true),
            new PoolEntry("not_today", 1.5, 1, 1, true)
        )));
    }
}
