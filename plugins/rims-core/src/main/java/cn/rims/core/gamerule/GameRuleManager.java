package cn.rims.core.gamerule;

import org.bukkit.Bukkit;
import org.bukkit.GameRule;
import org.bukkit.World;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 栈式引用计数 GameRule 接管器：按 owner 保存各自请求值，释放非顶层或顶层时精准回退，最后一个退出恢复原值。
 */
public final class GameRuleManager {
    private record RuleKey(UUID worldUid, GameRule<?> rule) {}

    private static final class RuleLease<T> {
        final T originalValue;
        final LinkedHashMap<String, T> ownerValues = new LinkedHashMap<>();

        RuleLease(T originalValue) {
            this.originalValue = originalValue;
        }

        T topValue() {
            T last = null;
            for (T v : ownerValues.values()) {
                last = v;
            }
            return last;
        }
    }

    private final Map<RuleKey, RuleLease<?>> leases = new HashMap<>();

    @SuppressWarnings("unchecked")
    public <T> void acquire(World world, GameRule<T> rule, String owner, T value) {
        if (world == null || rule == null || owner == null || value == null) return;
        RuleKey key = new RuleKey(world.getUID(), rule);
        T currentOriginal = world.getGameRuleValue(rule);
        world.setGameRule(rule, value);
        RuleLease<T> lease = (RuleLease<T>) leases.computeIfAbsent(key, k -> new RuleLease<>(currentOriginal));
        lease.ownerValues.remove(owner);
        lease.ownerValues.put(owner, value);
    }

    @SuppressWarnings("unchecked")
    public <T> void release(World world, GameRule<T> rule, String owner) {
        if (world == null || rule == null || owner == null) return;
        RuleKey key = new RuleKey(world.getUID(), rule);
        RuleLease<T> lease = (RuleLease<T>) leases.get(key);
        if (lease == null || lease.ownerValues.remove(owner) == null) {
            return;
        }
        if (lease.ownerValues.isEmpty()) {
            leases.remove(key);
            if (lease.originalValue != null) {
                world.setGameRule(rule, lease.originalValue);
            }
        } else {
            T fallback = lease.topValue();
            if (fallback != null) {
                world.setGameRule(rule, fallback);
            }
        }
    }

    public void clearWorld(UUID worldUid) {
        leases.keySet().removeIf(k -> k.worldUid().equals(worldUid));
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public void restoreAll() {
        for (var entry : leases.entrySet()) {
            World world = Bukkit.getWorld(entry.getKey().worldUid());
            if (world != null && entry.getValue().originalValue != null) {
                world.setGameRule((GameRule) entry.getKey().rule(), entry.getValue().originalValue);
            }
        }
        leases.clear();
    }
}
