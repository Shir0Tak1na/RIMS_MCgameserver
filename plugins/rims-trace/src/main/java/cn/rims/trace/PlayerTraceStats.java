package cn.rims.trace;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class PlayerTraceStats {
    private final UUID playerId;
    private String lastKnownName;
    private double totalDealt;
    private double totalTaken;
    private double totalHealed;
    private final Map<UUID, Double> dealtTo = new HashMap<>();
    private final Map<UUID, Double> takenFrom = new HashMap<>();
    private DamageRecord lastTaken;
    private DamageRecord lastDealt;

    public PlayerTraceStats(UUID playerId, String name) {
        this.playerId = playerId;
        this.lastKnownName = name;
    }

    public UUID playerId() {
        return playerId;
    }

    public String name() {
        return lastKnownName;
    }

    public void setName(String name) {
        this.lastKnownName = name;
    }

    public double totalDealt() {
        return totalDealt;
    }

    public double totalTaken() {
        return totalTaken;
    }

    public double totalHealed() {
        return totalHealed;
    }

    public void addDealt(UUID victimId, double amount) {
        this.totalDealt += amount;
        if (victimId != null) {
            dealtTo.merge(victimId, amount, Double::sum);
        }
    }

    public void addTaken(UUID attackerId, double amount) {
        this.totalTaken += amount;
        if (attackerId != null) {
            takenFrom.merge(attackerId, amount, Double::sum);
        }
    }

    public void addHealed(double amount) {
        this.totalHealed += amount;
    }

    public double dealtTo(UUID other) {
        return dealtTo.getOrDefault(other, 0.0);
    }

    public double takenFrom(UUID other) {
        return takenFrom.getOrDefault(other, 0.0);
    }

    public Map<UUID, Double> allDealtTo() {
        return Collections.unmodifiableMap(dealtTo);
    }

    public DamageRecord lastTaken() {
        return lastTaken;
    }

    public void setLastTaken(DamageRecord lastTaken) {
        this.lastTaken = lastTaken;
    }

    public DamageRecord lastDealt() {
        return lastDealt;
    }

    public void setLastDealt(DamageRecord lastDealt) {
        this.lastDealt = lastDealt;
    }
}
