package io.github.shir0tak1na.rims.spike.recovery;

/** Durable audit phases for the RFM-007 experiment. The player's persisted marker is authoritative. */
public enum RecoveryPhase { CAPTURED, PERSISTED, ARMED, RESTORING, RESTORED, RESTORED_DEGRADED, RECOVERY_REQUIRED, ARCHIVED }
