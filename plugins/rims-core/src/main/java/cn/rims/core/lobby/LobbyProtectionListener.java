package cn.rims.core.lobby;

import cn.rims.core.RimsCorePlugin;
import org.bukkit.GameMode;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.CreatureSpawnEvent;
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

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onNaturalCreatureSpawn(CreatureSpawnEvent event) {
        String worldName = event.getLocation().getWorld().getName();
        String lobbyWorld = core.getConfig().getString("lobby.world", "lobby");
        boolean managed = worldName.equals(lobbyWorld)
            || core.dimensions().managedArenas().containsKey(worldName)
            || worldName.endsWith("_arena");
        if (!managed) return;

        // 仅允许插件/命令/刷怪蛋显式生成（如 SWON 尸潮），屏蔽一切自然刷怪、区块生成小动物、巡逻队、幻翼与流浪商人
        CreatureSpawnEvent.SpawnReason reason = event.getSpawnReason();
        if (reason != CreatureSpawnEvent.SpawnReason.CUSTOM
            && reason != CreatureSpawnEvent.SpawnReason.COMMAND
            && reason != CreatureSpawnEvent.SpawnReason.SPAWNER_EGG
            && reason != CreatureSpawnEvent.SpawnReason.DISPENSE_EGG
            && reason != CreatureSpawnEvent.SpawnReason.SHOULDER_ENTITY) {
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
