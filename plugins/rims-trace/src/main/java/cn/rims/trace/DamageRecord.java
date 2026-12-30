package cn.rims.trace;

import java.util.UUID;

public record DamageRecord(
    long timestampMillis,
    UUID attackerId,
    String attackerName,
    UUID victimId,
    String victimName,
    String weaponName,
    String category,
    String causeDetail,
    double expectedDamage,
    double actualDamage,
    double percent,
    boolean showPercent,
    double armorReduction,
    double resistanceReduction,
    double magicReduction,
    double absorptionReduction
) {}
