package cn.rims.core.lobby;

import cn.rims.core.RimsCorePlugin;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.FoodLevelChangeEvent;
import org.bukkit.event.player.PlayerMoveEvent;

/**
 * 主世界大厅保护监听器：完全由 rims-core/config.yml 的 lobby.protect.* 控制并支持热生效。
 */
public final class LobbyProtectionListener implements Listener {
    private final RimsCorePlugin core;

    public LobbyProtectionListener(RimsCorePlugin core) {
        this.core = core;
    }

    private boolean inLobby(Player player) {
        String lobbyWorld = core.getConfig().getString("lobby.world", "world");
        return player.getWorld().getName().equals(lobbyWorld);
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Player p = event.getPlayer();
        if (!inLobby(p) || p.getGameMode() == GameMode.CREATIVE) return;
        if (core.getConfig().getBoolean("lobby.protect.prevent-block-break", true)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        Player p = event.getPlayer();
        if (!inLobby(p) || p.getGameMode() == GameMode.CREATIVE) return;
        if (core.getConfig().getBoolean("lobby.protect.prevent-block-place", true)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHunger(FoodLevelChangeEvent event) {
        if (!(event.getEntity() instanceof Player p) || !inLobby(p)) return;
        if (core.getConfig().getBoolean("lobby.protect.prevent-hunger", true)) {
            event.setCancelled(true);
            p.setFoodLevel(20);
        }
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player p) || !inLobby(p)) return;
        if (core.getConfig().getBoolean("lobby.protect.prevent-damage", true)) {
            event.setCancelled(true);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onVoidMove(PlayerMoveEvent event) {
        Player p = event.getPlayer();
        if (!inLobby(p) || p.getGameMode() == GameMode.CREATIVE || p.getGameMode() == GameMode.SPECTATOR) return;
        if (!core.getConfig().getBoolean("lobby.protect.void-rescue", true)) return;
        double voidY = core.getConfig().getDouble("lobby.protect.void-y", 0.0);
        if (event.getTo().getY() < voidY) {
            core.dimensions().sendToLobby(p);
        }
    }
}
