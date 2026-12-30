package cn.rims.trace;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityRegainHealthEvent;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * 通用伤害追溯核心（对应 trace: 命名空间）。
 */
public final class TraceManager implements Listener {
    private final Set<UUID> trackedPlayers = new HashSet<>();
    private final Map<UUID, PlayerTraceStats> statsMap = new HashMap<>();
    private TraceSessionConfig config = TraceSessionConfig.defaults();

    public void configure(TraceSessionConfig config) {
        this.config = config == null ? TraceSessionConfig.defaults() : config;
    }

    public TraceSessionConfig config() {
        return config;
    }

    public void enablePlayer(Player player) {
        trackedPlayers.add(player.getUniqueId());
        statsMap.computeIfAbsent(player.getUniqueId(), id -> new PlayerTraceStats(id, player.getName()))
            .setName(player.getName());
    }

    public void disablePlayer(UUID playerId) {
        trackedPlayers.remove(playerId);
    }

    public boolean isTracked(UUID playerId) {
        return trackedPlayers.contains(playerId);
    }

    public int trackedCount() {
        return trackedPlayers.size();
    }

    public void resetAll() {
        statsMap.clear();
        for (UUID id : trackedPlayers) {
            Player p = Bukkit.getPlayer(id);
            if (p != null) {
                statsMap.put(id, new PlayerTraceStats(id, p.getName()));
            }
        }
    }

    public void resetPlayer(Player player) {
        statsMap.put(player.getUniqueId(), new PlayerTraceStats(player.getUniqueId(), player.getName()));
    }

    public Optional<PlayerTraceStats> stats(UUID playerId) {
        return Optional.ofNullable(statsMap.get(playerId));
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDamage(EntityDamageEvent event) {
        if (!(event.getEntity() instanceof Player victim)) {
            return;
        }
        if (!trackedPlayers.contains(victim.getUniqueId())) {
            return;
        }

        double rawDamage = event.getDamage();
        double finalDamage = event.getFinalDamage();
        if (finalDamage <= 0.0 && rawDamage <= 0.0) {
            return;
        }

        DamageSource source = event.getDamageSource();
        Player attacker = resolveAttacker(source);
        if (attacker != null && attacker.getUniqueId().equals(victim.getUniqueId())) {
            attacker = null;
        }

        CauseLabel cause = classifyDamage(source);
        String weaponName = attacker == null ? "" : resolveWeaponName(attacker);

        @SuppressWarnings("deprecation")
        double armorRed = -event.getDamage(EntityDamageEvent.DamageModifier.ARMOR);
        @SuppressWarnings("deprecation")
        double resRed = -event.getDamage(EntityDamageEvent.DamageModifier.RESISTANCE);
        @SuppressWarnings("deprecation")
        double magicRed = -event.getDamage(EntityDamageEvent.DamageModifier.MAGIC);
        @SuppressWarnings("deprecation")
        double absRed = -event.getDamage(EntityDamageEvent.DamageModifier.ABSORPTION);

        double actualDealt = Math.max(0.0, finalDamage + Math.max(0.0, absRed));
        double expected;
        boolean showPercent;
        if (attacker != null) {
            expected = Math.max(1.0, computeBaseWeaponDamage(attacker));
            showPercent = true;
        } else {
            expected = Math.max(0.1, rawDamage);
            showPercent = resRed > 0.01 || armorRed > 0.01 || magicRed > 0.01;
        }
        double percent = (actualDealt / expected) * 100.0;

        DamageRecord record = new DamageRecord(
            System.currentTimeMillis(),
            attacker == null ? null : attacker.getUniqueId(),
            attacker == null ? null : attacker.getName(),
            victim.getUniqueId(),
            victim.getName(),
            weaponName,
            cause.category(),
            cause.detail(),
            expected,
            actualDealt,
            percent,
            showPercent,
            Math.max(0.0, armorRed),
            Math.max(0.0, resRed),
            Math.max(0.0, magicRed),
            Math.max(0.0, absRed)
        );

        PlayerTraceStats victimStats = statsMap.computeIfAbsent(
            victim.getUniqueId(), id -> new PlayerTraceStats(id, victim.getName())
        );
        victimStats.setName(victim.getName());
        victimStats.addTaken(attacker == null ? null : attacker.getUniqueId(), actualDealt);
        victimStats.setLastDamage(record);

        if (attacker != null) {
            final String attackerName = attacker.getName();
            PlayerTraceStats atkStats = statsMap.computeIfAbsent(
                attacker.getUniqueId(), id -> new PlayerTraceStats(id, attackerName)
            );
            atkStats.setName(attackerName);
            atkStats.addDealt(victim.getUniqueId(), actualDealt);
            atkStats.setLastDamage(record);

            sendHitActionBar(attacker, record);
        }
        sendHurtActionBar(victim, record);

        if (config.floatingDamageHandler() != null && actualDealt > 0.0) {
            config.floatingDamageHandler().accept(victim, actualDealt);
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onHeal(EntityRegainHealthEvent event) {
        if (!(event.getEntity() instanceof Player player)) {
            return;
        }
        if (!trackedPlayers.contains(player.getUniqueId())) {
            return;
        }
        PlayerTraceStats st = statsMap.computeIfAbsent(
            player.getUniqueId(), id -> new PlayerTraceStats(id, player.getName())
        );
        st.addHealed(Math.max(0.0, event.getAmount()));
    }

    @EventHandler(priority = EventPriority.MONITOR)
    public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getPlayer();
        if (!trackedPlayers.contains(victim.getUniqueId())) {
            return;
        }
        PlayerTraceStats victimStats = statsMap.get(victim.getUniqueId());
        DamageRecord last = victimStats == null ? null : victimStats.lastDamage();
        if (last == null) {
            return;
        }

        if (config.killSummaryHandler() != null) {
            config.killSummaryHandler().accept(victim, last);
        } else if (config.broadcastKillSummary()) {
            broadcastKillSummary(victim, last);
        }
    }

    public void broadcastKillSummary(Player victim, DamageRecord last) {
        if (last.attackerId() != null) {
            PlayerTraceStats vStats = statsMap.get(victim.getUniqueId());
            PlayerTraceStats aStats = statsMap.get(last.attackerId());
            double aToV = aStats == null ? last.actualDamage() : aStats.dealtTo(victim.getUniqueId());
            double vToA = vStats == null ? 0.0 : vStats.dealtTo(last.attackerId());

            Bukkit.broadcast(Component.text("━━━ 伤害追溯 · 淘汰公示 ━━━", NamedTextColor.GOLD));
            Bukkit.broadcast(Component.text(
                String.format(Locale.ROOT, "致死一击：%s 使用 [%s] 造成 %.1f（本应 %.1f · %.1f%%）",
                    last.attackerName(), last.weaponName(), last.actualDamage(), last.expectedDamage(), last.percent()),
                NamedTextColor.WHITE
            ));
            Bukkit.broadcast(Component.text(
                String.format(Locale.ROOT, "交锋：%s 对 %s 共 %.1f ｜ %s 对 %s 共 %.1f",
                    last.attackerName(), victim.getName(), aToV,
                    victim.getName(), last.attackerName(), vToA),
                NamedTextColor.AQUA
            ));
        } else {
            Bukkit.broadcast(Component.text(
                String.format(Locale.ROOT, "[追溯] %s 死于 %s（%s），致死伤害 %.1f",
                    victim.getName(), last.category(), last.causeDetail(), last.actualDamage()),
                NamedTextColor.GRAY
            ));
        }
    }

    public void broadcastLeaderboard() {
        List<PlayerTraceStats> byDealt = statsMap.values().stream()
            .filter(s -> s.totalDealt() > 0.0)
            .sorted(Comparator.comparingDouble(PlayerTraceStats::totalDealt).reversed())
            .limit(3)
            .toList();
        List<PlayerTraceStats> byTaken = statsMap.values().stream()
            .filter(s -> s.totalTaken() > 0.0)
            .sorted(Comparator.comparingDouble(PlayerTraceStats::totalTaken).reversed())
            .limit(3)
            .toList();

        Bukkit.broadcast(Component.text("━━━ 本局伤害排行榜 ━━━", NamedTextColor.GOLD));
        if (!byDealt.isEmpty()) {
            StringBuilder sb = new StringBuilder("总输出 Top3：");
            for (int i = 0; i < byDealt.size(); i++) {
                if (i > 0) sb.append(" ｜ ");
                sb.append("#").append(i + 1).append(" ").append(byDealt.get(i).name())
                    .append(" ").append(fmt(byDealt.get(i).totalDealt()));
            }
            Bukkit.broadcast(Component.text(sb.toString(), NamedTextColor.GREEN));
        }
        if (!byTaken.isEmpty()) {
            StringBuilder sb = new StringBuilder("总承伤 Top3：");
            for (int i = 0; i < byTaken.size(); i++) {
                if (i > 0) sb.append(" ｜ ");
                sb.append("#").append(i + 1).append(" ").append(byTaken.get(i).name())
                    .append(" ").append(fmt(byTaken.get(i).totalTaken()));
            }
            Bukkit.broadcast(Component.text(sb.toString(), NamedTextColor.RED));
        }
    }

    public void showPersonalPanel(Player player) {
        PlayerTraceStats st = statsMap.get(player.getUniqueId());
        double atk = computeBaseWeaponDamage(player);
        AttributeInstance armorAttr = player.getAttribute(Attribute.ARMOR);
        double armor = armorAttr == null ? 0.0 : armorAttr.getValue();
        PotionEffect res = player.getPotionEffect(PotionEffectType.RESISTANCE);
        int resLv = res == null ? 0 : res.getAmplifier() + 1;

        player.sendMessage(Component.text("━━━ 伤害追溯 · 个人面板 ━━━", NamedTextColor.GOLD));
        player.sendMessage(Component.text(
            String.format(Locale.ROOT, "当前武器：%s（基础攻 %.1f）｜ 护甲 %.1f ｜ 抗性提升 %d",
                resolveWeaponName(player), atk, armor, resLv),
            NamedTextColor.AQUA
        ));
        if (st == null) {
            player.sendMessage(Component.text("本局尚无战斗记录。", NamedTextColor.GRAY));
            return;
        }
        player.sendMessage(Component.text(
            String.format(Locale.ROOT, "本局累计：输出 %.1f ｜ 承伤 %.1f ｜ 回复 %.1f",
                st.totalDealt(), st.totalTaken(), st.totalHealed()),
            NamedTextColor.WHITE
        ));
    }

    public void showLastDamagePanel(Player player) {
        PlayerTraceStats st = statsMap.get(player.getUniqueId());
        DamageRecord r = st == null ? null : st.lastDamage();
        if (r == null) {
            player.sendMessage(Component.text("[追溯] 暂无最近一次伤害记录。", NamedTextColor.GRAY));
            return;
        }
        player.sendMessage(Component.text("━━━ 伤害追溯 · 最近一次伤害 ━━━", NamedTextColor.GOLD));
        player.sendMessage(Component.text(
            String.format(Locale.ROOT, "来源：%s ｜ 类别：%s（%s）｜ 武器：%s",
                r.attackerName() == null ? "环境" : r.attackerName(),
                r.category(), r.causeDetail(), r.weaponName().isEmpty() ? "-" : r.weaponName()),
            NamedTextColor.WHITE
        ));
        player.sendMessage(Component.text(
            String.format(Locale.ROOT, "伤害：实测 %.1f / 本应 %.1f（%.1f%%）",
                r.actualDamage(), r.expectedDamage(), r.percent()),
            percentColor(r.percent())
        ));
        player.sendMessage(Component.text(
            String.format(Locale.ROOT, "减伤明细：护甲 -%.1f ｜ 抗性 -%.1f ｜ 保护附魔 -%.1f ｜ 吸收 -%.1f",
                r.armorReduction(), r.resistanceReduction(), r.magicReduction(), r.absorptionReduction()),
            NamedTextColor.GRAY
        ));
    }

    private void sendHitActionBar(Player attacker, DamageRecord r) {
        Component msg = Component.text("命中 " + fmt(r.actualDamage()) + " · ", NamedTextColor.WHITE)
            .append(Component.text(fmt(r.percent()) + "%", percentColor(r.percent())));
        attacker.sendActionBar(msg);
    }

    private void sendHurtActionBar(Player victim, DamageRecord r) {
        if (r.attackerId() != null) {
            Component msg = Component.text("受到 " + fmt(r.actualDamage()) + " " + r.category() + " · ", NamedTextColor.WHITE)
                .append(Component.text(fmt(r.percent()) + "%", percentColor(r.percent())));
            victim.sendActionBar(msg);
        } else {
            Component msg = Component.text("受到 " + fmt(r.actualDamage()) + " " + r.category() + "（" + r.causeDetail() + "）", NamedTextColor.WHITE);
            if (r.showPercent()) {
                msg = msg.append(Component.text(" · ", NamedTextColor.GRAY))
                    .append(Component.text(fmt(r.percent()) + "%", percentColor(r.percent())));
            }
            victim.sendActionBar(msg);
        }
    }

    private static NamedTextColor percentColor(double percent) {
        if (percent > 100.05) return NamedTextColor.GREEN;
        if (percent < 99.95) return NamedTextColor.RED;
        return NamedTextColor.GRAY;
    }

    private static String fmt(double val) {
        return String.format(Locale.ROOT, "%.1f", val);
    }

    private static Player resolveAttacker(DamageSource source) {
        Entity causing = source.getCausingEntity();
        if (causing instanceof Player p) return p;
        Entity direct = source.getDirectEntity();
        if (direct instanceof Player p) return p;
        if (direct instanceof Projectile proj && proj.getShooter() instanceof Player p) return p;
        return null;
    }

    private String resolveWeaponName(Player attacker) {
        ItemStack hand = attacker.getInventory().getItemInMainHand();
        if (config.weaponNameProvider() != null) {
            String custom = config.weaponNameProvider().apply(attacker, hand);
            if (custom != null && !custom.isBlank()) {
                return custom;
            }
        }
        if (hand.getType() == Material.AIR) {
            return "空手";
        }
        ItemMeta meta = hand.getItemMeta();
        if (meta != null && meta.hasDisplayName() && meta.displayName() != null) {
            return PlainTextComponentSerializer.plainText().serialize(meta.displayName());
        }
        return hand.getType().name().toLowerCase(Locale.ROOT);
    }

    private static double computeBaseWeaponDamage(Player attacker) {
        AttributeInstance attr = attacker.getAttribute(Attribute.ATTACK_DAMAGE);
        return attr == null ? 1.0 : Math.max(1.0, attr.getValue());
    }

    private record CauseLabel(String category, String detail) {}

    private static CauseLabel classifyDamage(DamageSource source) {
        DamageType type = source.getDamageType();
        if (type == DamageType.PLAYER_ATTACK || type == DamageType.MOB_ATTACK || type == DamageType.MOB_ATTACK_NO_AGGRO) {
            return new CauseLabel("近战", "近战");
        }
        if (type == DamageType.ARROW) return new CauseLabel("弹射物", "箭");
        if (type == DamageType.TRIDENT) return new CauseLabel("弹射物", "三叉戟");
        if (type == DamageType.FIREBALL || type == DamageType.UNATTRIBUTED_FIREBALL) return new CauseLabel("弹射物", "火球");
        if (type == DamageType.THROWN || type == DamageType.WIND_CHARGE) return new CauseLabel("弹射物", "投掷物");
        if (type == DamageType.EXPLOSION || type == DamageType.PLAYER_EXPLOSION) return new CauseLabel("爆炸", "爆炸");
        if (type == DamageType.FIREWORKS) return new CauseLabel("爆炸", "烟花");
        if (type == DamageType.FALL) return new CauseLabel("摔落", "摔落");
        if (type == DamageType.FLY_INTO_WALL) return new CauseLabel("摔落", "撞墙");
        if (type == DamageType.IN_FIRE || type == DamageType.ON_FIRE) return new CauseLabel("火焰", "火焰");
        if (type == DamageType.LAVA) return new CauseLabel("火焰", "岩浆");
        if (type == DamageType.HOT_FLOOR) return new CauseLabel("火焰", "岩浆块");
        if (type == DamageType.CAMPFIRE) return new CauseLabel("火焰", "营火");
        if (type == DamageType.STARVE) return new CauseLabel("持续", "饥饿");
        if (type == DamageType.WITHER) return new CauseLabel("持续", "凋零");
        if (type == DamageType.FREEZE) return new CauseLabel("持续", "冻伤");
        if (type == DamageType.DROWN) return new CauseLabel("窒息", "溺水");
        if (type == DamageType.IN_WALL) return new CauseLabel("窒息", "窒息");
        if (type == DamageType.OUT_OF_WORLD) return new CauseLabel("虚空", "虚空");
        if (type == DamageType.OUTSIDE_BORDER) return new CauseLabel("边界", "世界边界");
        if (type == DamageType.GENERIC_KILL) return new CauseLabel("强制", "致命伤害");
        if (type == DamageType.MAGIC || type == DamageType.INDIRECT_MAGIC) return new CauseLabel("环境", "魔法");
        if (type == DamageType.LIGHTNING_BOLT) return new CauseLabel("环境", "闪电");
        return new CauseLabel("环境", type.key().value());
    }
}
