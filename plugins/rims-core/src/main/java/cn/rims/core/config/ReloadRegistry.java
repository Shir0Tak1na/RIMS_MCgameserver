package cn.rims.core.config;

import org.bukkit.Bukkit;
import org.bukkit.plugin.Plugin;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * 统一配置热重载注册表。
 */
public final class ReloadRegistry {
    private final Map<String, RimsReloadable> handlers = new LinkedHashMap<>();

    public void register(String pluginName, RimsReloadable handler) {
        if (pluginName != null && handler != null) {
            handlers.put(pluginName, handler);
        }
    }

    public void unregister(String pluginName) {
        if (pluginName != null) {
            handlers.remove(pluginName);
        }
    }

    public Set<String> registeredPlugins() {
        return Set.copyOf(handlers.keySet());
    }

    /**
     * 重新从磁盘加载指定插件的 config.yml，并触发其内存重载回调。
     */
    public boolean reload(String pluginName) {
        Plugin plugin = Bukkit.getPluginManager().getPlugin(pluginName);
        if (plugin instanceof JavaPlugin jp && jp.isEnabled()) {
            jp.reloadConfig();
        }
        RimsReloadable handler = handlers.get(pluginName);
        if (handler != null) {
            handler.onRimsReload();
            return true;
        }
        return plugin != null && plugin.isEnabled();
    }

    /**
     * 仅触发内存重载回调（适用于刚通过 saveConfig() 写入新值后立即生效）。
     */
    public boolean notifyUpdated(String pluginName) {
        RimsReloadable handler = handlers.get(pluginName);
        if (handler != null) {
            handler.onRimsReload();
            return true;
        }
        return false;
    }

    public int reloadAll() {
        int count = 0;
        for (String name : Set.copyOf(handlers.keySet())) {
            if (reload(name)) {
                count++;
            }
        }
        return count;
    }
}
