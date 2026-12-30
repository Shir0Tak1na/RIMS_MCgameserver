package cn.rims.pit;

import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PitProfileStore {
    public static final class Profile {
        public int gold = 0;
        public int xp = 0;
        public int level = 1;
        public int kills = 0;
        public int deaths = 0;
        public int bestStreak = 0;
        public int prestige = 0;
    }

    private final File file;
    private final Map<UUID, Profile> profiles = new HashMap<>();

    public PitProfileStore(File dataFolder) {
        this.file = new File(dataFolder, "profiles.yml");
        load();
    }

    public Profile get(UUID uuid) {
        return profiles.computeIfAbsent(uuid, k -> new Profile());
    }

    public void load() {
        profiles.clear();
        if (!file.exists()) return;
        YamlConfiguration cfg = YamlConfiguration.loadConfiguration(file);
        for (String key : cfg.getKeys(false)) {
            try {
                UUID uuid = UUID.fromString(key);
                Profile p = new Profile();
                p.gold = cfg.getInt(key + ".gold", 0);
                p.xp = cfg.getInt(key + ".xp", 0);
                p.level = Math.max(1, cfg.getInt(key + ".level", 1));
                p.kills = cfg.getInt(key + ".kills", 0);
                p.deaths = cfg.getInt(key + ".deaths", 0);
                p.bestStreak = cfg.getInt(key + ".bestStreak", 0);
                p.prestige = cfg.getInt(key + ".prestige", 0);
                profiles.put(uuid, p);
            } catch (IllegalArgumentException ignored) {}
        }
    }

    public void save() {
        YamlConfiguration cfg = new YamlConfiguration();
        for (var entry : profiles.entrySet()) {
            String k = entry.getKey().toString();
            Profile p = entry.getValue();
            cfg.set(k + ".gold", p.gold);
            cfg.set(k + ".xp", p.xp);
            cfg.set(k + ".level", p.level);
            cfg.set(k + ".kills", p.kills);
            cfg.set(k + ".deaths", p.deaths);
            cfg.set(k + ".bestStreak", p.bestStreak);
            cfg.set(k + ".prestige", p.prestige);
        }
        try {
            if (!file.getParentFile().exists()) {
                file.getParentFile().mkdirs();
            }
            cfg.save(file);
        } catch (IOException ignored) {}
    }
}
