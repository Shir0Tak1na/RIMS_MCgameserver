package cn.rims.core.placeholder;

import org.bukkit.OfflinePlayer;

import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * R.I.M.S. 变量注册表：各插件无需直接依赖 PlaceholderAPI，只需向此处注册变量解析器即可。
 */
public final class PlaceholderRegistry {
    private final Map<String, Function<OfflinePlayer, String>> providers = new ConcurrentHashMap<>();

    public void register(String key, Function<OfflinePlayer, String> resolver) {
        if (key != null && resolver != null) {
            providers.put(key.toLowerCase(Locale.ROOT), resolver);
        }
    }

    public void unregister(String key) {
        if (key != null) {
            providers.remove(key.toLowerCase(Locale.ROOT));
        }
    }

    public String resolve(OfflinePlayer player, String params) {
        if (params == null) return null;
        Function<OfflinePlayer, String> fn = providers.get(params.toLowerCase(Locale.ROOT));
        if (fn == null) return null;
        try {
            String out = fn.apply(player);
            return out == null ? "" : out;
        } catch (Throwable ignored) {
            return "";
        }
    }
}
