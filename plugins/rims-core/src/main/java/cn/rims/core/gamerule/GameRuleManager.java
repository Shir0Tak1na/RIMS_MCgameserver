package cn.rims.core.gamerule;

import org.bukkit.GameRule;
import org.bukkit.World;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * 引用计数式 GameRule 接管器（对应 rims:gamerule/acquire & release）。
 * 首个 owner 接入时快照原值，最后一个 owner 释放时精准恢复原值。
 */
public final class GameRuleManager {
    private record RuleKey(String worldName, GameRule<?> rule) {}

    private static final class RuleLease<T> {
        final T originalValue;
        final Set<String> owners = new LinkedHashSet<>();

        RuleLease(T originalValue) {
            this.originalValue = originalValue;
        }
    }

    private final Map<RuleKey, RuleLease<?>> leases = new HashMap<>();

    @SuppressWarnings("unchecked")
    public <T> void acquire(World world, GameRule<T> rule, String owner, T value) {
        if (world == null || rule == null || owner == null) return;
        RuleKey key = new RuleKey(world.getName(), rule);
        RuleLease<T> lease = (RuleLease<T>) leases.computeIfAbsent(key, k -> new RuleLease<>(world.getGameRuleValue(rule)));
        lease.owners.add(owner);
        world.setGameRule(rule, value);
    }

    @SuppressWarnings("unchecked")
    public <T> void release(World world, GameRule<T> rule, String owner) {
        if (world == null || rule == null || owner == null) return;
        RuleKey key = new RuleKey(world.getName(), rule);
        RuleLease<T> lease = (RuleLease<T>) leases.get(key);
        if (lease == null || !lease.owners.remove(owner)) {
            return;
        }
        if (lease.owners.isEmpty()) {
            leases.remove(key);
            if (lease.originalValue != null) {
                world.setGameRule(rule, lease.originalValue);
            }
        }
    }
}
