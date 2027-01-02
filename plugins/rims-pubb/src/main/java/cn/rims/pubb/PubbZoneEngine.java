package cn.rims.pubb;

import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.Player;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

/**
 * PUBB 新版毒圈引擎（对齐上游 6f6dc703）：
 * - 原版 WorldBorder 固定在远方，不再用于毒圈；
 * - 连续平滑插值 A 边界（当前毒圈）与 B 边界（下阶段预告，缩圈时隐藏）；
 * - 围绕存活玩家近距离裁切渲染粒子墙（A=16 格红墙，B=8 格青墙）；
 * - 逐玩家暴露计时递增伤害：D(t) = D0 * min(1 + t/4000, 3)，D0 档位 0.1/0.5/0.75/1.0/1.25/1.5，终局 2.0；
 * - DEATHMATCH 收缩至 0x0。
 */
public final class PubbZoneEngine {
    private static final double[] D0_TIERS = {0.1, 0.5, 0.75, 1.0, 1.25, 1.5, 2.0};
    private static final Particle.DustOptions DUST_A = new Particle.DustOptions(Color.fromRGB(255, 45, 45), 1.6f);
    private static final Particle.DustOptions DUST_B = new Particle.DustOptions(Color.fromRGB(80, 230, 255), 1.2f);

    private double curCenterX = -0.5;
    private double curCenterZ = -0.5;
    private double curHalf = 120.0;

    private double startCenterX = -0.5;
    private double startCenterZ = -0.5;
    private double startHalf = 120.0;

    private double nextCenterX = -0.5;
    private double nextCenterZ = -0.5;
    private double nextHalf = 120.0;

    private boolean shrinking = false;
    private boolean showPrediction = false;
    private int shrinkElapsed = 0;
    private int shrinkDuration = 1;
    private double currentD0 = 0.1;
    private double exposureRampTicks = 4000.0;
    private double maxMultiplier = 3.0;
    private double damageScale = 1.0;
    private int renderTick = 0;

    public void configureFormula(double rampTicks, double maxMult, double scale) {
        this.exposureRampTicks = Math.max(100.0, rampTicks);
        this.maxMultiplier = Math.max(1.0, maxMult);
        this.damageScale = Math.max(0.0, scale);
    }

    private final Map<UUID, Integer> exposureTicks = new HashMap<>();

    public void init(World world, double finalCenterX, double finalCenterZ) {
        // 原版 WorldBorder 固定在远方
        world.getWorldBorder().setCenter(-0.5, -0.5);
        world.getWorldBorder().setSize(2000.0);

        this.curCenterX = -0.5;
        this.curCenterZ = -0.5;
        this.curHalf = 120.0;
        this.nextCenterX = finalCenterX;
        this.nextCenterZ = finalCenterZ;
        this.nextHalf = 120.0;
        this.shrinking = false;
        this.showPrediction = false;
        this.currentD0 = D0_TIERS[0];
        this.exposureTicks.clear();
    }

    public void reset() {
        this.shrinking = false;
        this.showPrediction = false;
        this.exposureTicks.clear();
    }

    public double curCenterX() { return curCenterX; }
    public double curCenterZ() { return curCenterZ; }
    public double curHalf() { return curHalf; }

    /**
     * 预告下一阶段安全区 B 边界（仍在当前 A 边界内）。
     */
    public void planNextZone(double targetDiameter, int tierIndex) {
        double targetHalf = Math.max(0.0, targetDiameter / 2.0);
        double maxOffset = Math.max(0.0, curHalf - targetHalf);
        if (maxOffset > 1.0) {
            ThreadLocalRandom rng = ThreadLocalRandom.current();
            double ang = rng.nextDouble(0, Math.PI * 2);
            double dist = rng.nextDouble(0, maxOffset * 0.85);
            this.nextCenterX = Math.clamp(curCenterX + Math.cos(ang) * dist, -118.0 + targetHalf, 118.0 - targetHalf);
            this.nextCenterZ = Math.clamp(curCenterZ + Math.sin(ang) * dist, -118.0 + targetHalf, 118.0 - targetHalf);
        } else {
            this.nextCenterX = curCenterX;
            this.nextCenterZ = curCenterZ;
        }
        this.nextHalf = targetHalf;
        this.showPrediction = targetHalf > 0.5;
        this.currentD0 = D0_TIERS[Math.clamp(tierIndex, 0, D0_TIERS.length - 1)];
    }

    /**
     * 开始平滑收缩至已规划的 B 边界（缩圈期间隐藏 B 预告）。
     */
    public void beginShrink(int durationTicks, int tierIndex) {
        this.startCenterX = curCenterX;
        this.startCenterZ = curCenterZ;
        this.startHalf = curHalf;
        this.shrinkElapsed = 0;
        this.shrinkDuration = Math.max(1, durationTicks);
        this.shrinking = true;
        this.showPrediction = false;
        this.currentD0 = D0_TIERS[Math.clamp(tierIndex, 0, D0_TIERS.length - 1)];
    }

    /**
     * 死斗模式：直接收缩至 0x0。
     */
    public void beginDeathmatchShrink(int durationTicks) {
        this.nextCenterX = curCenterX;
        this.nextCenterZ = curCenterZ;
        this.nextHalf = 0.0;
        beginShrink(durationTicks, D0_TIERS.length - 1);
    }

    public void tick(World world, List<Player> alivePlayers) {
        if (shrinking) {
            shrinkElapsed++;
            double t = Math.clamp((double) shrinkElapsed / (double) shrinkDuration, 0.0, 1.0);
            curCenterX = startCenterX + (nextCenterX - startCenterX) * t;
            curCenterZ = startCenterZ + (nextCenterZ - startCenterZ) * t;
            curHalf = startHalf + (nextHalf - startHalf) * t;
            if (shrinkElapsed >= shrinkDuration) {
                shrinking = false;
            }
        }

        renderTick++;
        // 每 4 tick 渲染一次近距离裁切粒子墙
        if (renderTick % 4 == 0) {
            for (Player p : alivePlayers) {
                if (!p.getWorld().equals(world)) continue;
                renderClippedRect(p, curCenterX, curCenterZ, curHalf, 16.0, DUST_A);
                if (showPrediction) {
                    renderClippedRect(p, nextCenterX, nextCenterZ, nextHalf, 8.0, DUST_B);
                }
            }
        }

        // 每 tick 累计暴露时间，每 20 tick (1s) 结算一次递增毒圈伤害 D(t)=D0*min(1+t/4000, 3)
        for (Player p : alivePlayers) {
            if (!p.getWorld().equals(world)) continue;
            if (isOutsideA(p.getLocation())) {
                int exp = exposureTicks.merge(p.getUniqueId(), 1, Integer::sum);
                if (exp % 20 == 0) {
                    double mult = Math.min(maxMultiplier, 1.0 + exp / exposureRampTicks);
                    double dmg = currentD0 * mult * damageScale;
                    if (dmg > 0.0) {
                        DamageSource src = DamageSource.builder(DamageType.OUT_OF_WORLD).build();
                        p.damage(dmg, src);
                    }
                }
            } else {
                exposureTicks.remove(p.getUniqueId());
            }
        }
    }

    public boolean isOutsideA(Location loc) {
        if (curHalf <= 0.05) return true;
        return Math.abs(loc.getX() - curCenterX) > curHalf
            || Math.abs(loc.getZ() - curCenterZ) > curHalf;
    }

    private void renderClippedRect(Player p, double cx, double cz, double half, double clipDist, Particle.DustOptions dust) {
        if (half <= 0.1) return;
        double px = p.getLocation().getX();
        double py = p.getLocation().getY();
        double pz = p.getLocation().getZ();
        double minX = cx - half, maxX = cx + half;
        double minZ = cz - half, maxZ = cz + half;

        // 仅渲染距离玩家 clipDist 内的边段
        if (Math.abs(pz - minZ) <= clipDist) drawLineX(p, Math.max(minX, px - clipDist), Math.min(maxX, px + clipDist), minZ, py, dust);
        if (Math.abs(pz - maxZ) <= clipDist) drawLineX(p, Math.max(minX, px - clipDist), Math.min(maxX, px + clipDist), maxZ, py, dust);
        if (Math.abs(px - minX) <= clipDist) drawLineZ(p, Math.max(minZ, pz - clipDist), Math.min(maxZ, pz + clipDist), minX, py, dust);
        if (Math.abs(px - maxX) <= clipDist) drawLineZ(p, Math.max(minZ, pz - clipDist), Math.min(maxZ, pz + clipDist), maxX, py, dust);
    }

    private void drawLineX(Player p, double x1, double x2, double z, double baseY, Particle.DustOptions dust) {
        if (x1 > x2) return;
        for (double x = x1; x <= x2; x += 2.0) {
            for (double dy = 0.5; dy <= 4.5; dy += 2.0) {
                p.spawnParticle(Particle.DUST, x, baseY + dy, z, 1, 0, 0, 0, 0, dust);
            }
        }
    }

    private void drawLineZ(Player p, double z1, double z2, double x, double baseY, Particle.DustOptions dust) {
        if (z1 > z2) return;
        for (double z = z1; z <= z2; z += 2.0) {
            for (double dy = 0.5; dy <= 4.5; dy += 2.0) {
                p.spawnParticle(Particle.DUST, x, baseY + dy, z, 1, 0, 0, 0, 0, dust);
            }
        }
    }
}
