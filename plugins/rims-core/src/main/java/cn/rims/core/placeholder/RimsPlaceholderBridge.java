package cn.rims.core.placeholder;

import cn.rims.core.RimsCorePlugin;
import me.clip.placeholderapi.expansion.PlaceholderExpansion;
import org.bukkit.OfflinePlayer;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * 隔离的 PlaceholderAPI 桥接类（仅在服务端安装了 PlaceholderAPI 时加载）。
 * 暴露所有 %rims_<key>% 变量。
 */
public final class RimsPlaceholderBridge extends PlaceholderExpansion {
    private final RimsCorePlugin core;

    public RimsPlaceholderBridge(RimsCorePlugin core) {
        this.core = core;
    }

    @Override
    public @NotNull String getIdentifier() {
        return "rims";
    }

    @Override
    public @NotNull String getAuthor() {
        return "RIMS Studios";
    }

    @Override
    public @NotNull String getVersion() {
        return core.getPluginMeta().getVersion();
    }

    @Override
    public boolean persist() {
        return true;
    }

    @Override
    public @Nullable String onRequest(OfflinePlayer player, @NotNull String params) {
        return core.placeholders().resolve(player, params);
    }
}
