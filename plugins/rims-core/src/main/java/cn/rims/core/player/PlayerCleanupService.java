package cn.rims.core.player;

import cn.rims.core.RimsCorePlugin;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.util.Vector;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 统一玩家瞬态重置与离线重连兜底清理服务。
 * 解决“停局时玩家离线导致属性/药水/比赛装备永久滞留场地世界”的跨插件共性漏洞。
 */
public final class PlayerCleanupService {
    private final RimsCorePlugin core;
    private final Set<UUID> pendingLobbyReset = ConcurrentHashMap.newKeySet();

    public PlayerCleanupService(RimsCorePlugin core) {
        this.core = core;
    }

    /**
     * 标记一名离线玩家需要在下次登录时强制清理背包、药水、属性并送回大厅。
     */
    public void markPendingReset(UUID playerId) {
        if (playerId != null) {
            pendingLobbyReset.add(playerId);
        }
    }

    public void clearPendingReset(UUID playerId) {
        if (playerId != null) {
            pendingLobbyReset.remove(playerId);
        }
    }

    /**
     * 将玩家恢复到干净的大厅默认状态（背包、药水、火、摔落、插身箭、动量、基础属性）。
     */
    public void resetToCleanState(Player player, GameMode targetMode, boolean clearInventory) {
        if (player == null) return;
        if (clearInventory) {
            player.getInventory().clear();
        }
        for (PotionEffect eff : player.getActivePotionEffects()) {
            player.removePotionEffect(eff.getType());
        }
        player.setFireTicks(0);
        player.setFreezeTicks(0);
        player.setFallDistance(0.0f);
        player.setArrowsInBody(0);
        player.setVelocity(new Vector(0, 0, 0));
        player.setLevel(0);
        player.setExp(0.0f);
        player.setTotalExperience(0);

        AttributeInstance maxHp = player.getAttribute(Attribute.MAX_HEALTH);
        if (maxHp != null) maxHp.setBaseValue(20.0);
        AttributeInstance grav = player.getAttribute(Attribute.GRAVITY);
        if (grav != null) grav.setBaseValue(0.08);
        AttributeInstance jump = player.getAttribute(Attribute.JUMP_STRENGTH);
        if (jump != null) jump.setBaseValue(0.42);
        AttributeInstance scale = player.getAttribute(Attribute.SCALE);
        if (scale != null) scale.setBaseValue(1.0);

        double cap = maxHp == null ? 20.0 : maxHp.getValue();
        player.setHealth(Math.min(cap, 20.0));
        player.setFoodLevel(20);
        player.setSaturation(20.0f);
        if (targetMode != null) {
            player.setGameMode(targetMode);
        }
    }

    /**
     * 安全送回大厅：在线则立即清理并传送；离线则登记待重连兜底。
     */
    public void returnToLobbyOrDefer(UUID playerId, boolean clearInventory) {
        Player p = Bukkit.getPlayer(playerId);
        if (p == null || !p.isOnline()) {
            markPendingReset(playerId);
            return;
        }
        if (p.isDead()) {
            markPendingReset(playerId);
            p.setRespawnLocation(core.dimensions().lobbyLocation(), true);
            return;
        }
        pendingLobbyReset.remove(playerId);
        resetToCleanState(p, GameMode.ADVENTURE, clearInventory);
        core.dimensions().sendToLobby(p);
    }

    /**
     * 玩家登录时兜底：若存在待清理标记，或上线位于受控场地世界且无任何玩法正在运行，立即清理并送回大厅。
     */
    public void handlePlayerJoin(Player player) {
        boolean flagged = pendingLobbyReset.remove(player.getUniqueId());
        boolean strandedInArena = core.dimensions().managedArenas().containsKey(player.getWorld().getName())
            && core.games().findRunningGame(null).isEmpty();
        if (flagged || strandedInArena) {
            Bukkit.getScheduler().runTaskLater(core, () -> {
                if (player.isOnline()) {
                    resetToCleanState(player, GameMode.ADVENTURE, true);
                    core.dimensions().sendToLobby(player);
                }
            }, 1L);
        }
    }

    public boolean consumePendingResetOnRespawn(Player player) {
        return pendingLobbyReset.remove(player.getUniqueId());
    }
}
