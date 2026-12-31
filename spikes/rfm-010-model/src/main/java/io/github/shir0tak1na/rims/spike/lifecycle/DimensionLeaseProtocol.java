package io.github.shir0tak1na.rims.spike.lifecycle;

import java.nio.charset.StandardCharsets;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/** Pure-Java reference protocol for ADR-REV-002 v2. No Minecraft, filesystem or production behavior. */
public final class DimensionLeaseProtocol {
    public enum State { AVAILABLE, RESERVED, ACTIVE, RELEASING, RESETTING, QUARANTINED, RECOVERING }
    public record Fence(String dimensionKey, String instanceId, UUID leaseId, long generation) {}
    public record LeaseRecord(String dimensionKey, State state, String instanceId, UUID leaseId, long generation, long createdAt, long lastHeartbeat, String recoveryPhase, boolean cleanupVerified, int activeTasks) {}
    public interface Journal { void append(LeaseRecord record) throws Exception; }
    public static final class ProtocolException extends IllegalStateException { public final String code; ProtocolException(String code, String detail) { super(code + (detail.isBlank() ? "" : " " + detail)); this.code = code; } }

    private final Journal journal;
    private final Map<String, LeaseRecord> records = new LinkedHashMap<>();

    public DimensionLeaseProtocol(Journal journal) { this.journal = Objects.requireNonNull(journal, "journal"); }

    /** Restart: only clean AVAILABLE survives as allocatable. Every persisted in-flight state becomes QUARANTINED before allocation is allowed. */
    public void recoverOnStartup(Collection<LeaseRecord> persisted) {
        java.util.List<LeaseRecord> snapshot = List.copyOf(persisted);
        synchronized (this) {
            records.clear();
            for (LeaseRecord r : snapshot) records.put(r.dimensionKey(), r);
            for (LeaseRecord r : snapshot) if (r.state() != State.AVAILABLE) quarantine(r.dimensionKey(), "CRASH_RECOVERY_REQUIRED", r.lastHeartbeat());
        }
    }

    public synchronized LeaseRecord provision(String dimensionKey, long now) { requireKey(dimensionKey); if (records.containsKey(dimensionKey)) throw new ProtocolException("DIMENSION_EXISTS", dimensionKey); LeaseRecord r = new LeaseRecord(dimensionKey, State.AVAILABLE, null, null, 0, now, now, "", false, 0); commit(r); return r; }
    public synchronized LeaseRecord get(String dimensionKey) { LeaseRecord r = records.get(dimensionKey); if (r == null) throw new ProtocolException("DIMENSION_UNKNOWN", dimensionKey); return r; }

    /** Atomic allocation: persistence of RESERVED+new generation completes before the fence is returned. */
    public synchronized Fence reserve(String dimensionKey, String instanceId, long now) {
        requireKey(dimensionKey); if (instanceId == null || instanceId.isBlank()) throw new ProtocolException("INSTANCE_INVALID", "");
        LeaseRecord r = get(dimensionKey); if (r.state() != State.AVAILABLE) throw new ProtocolException("NOT_AVAILABLE", r.state().name());
        long generation = Math.addExact(r.generation(), 1);
        UUID leaseId = UUID.nameUUIDFromBytes((dimensionKey + "|" + generation + "|" + instanceId + "|" + now).getBytes(StandardCharsets.UTF_8));
        LeaseRecord next = new LeaseRecord(dimensionKey, State.RESERVED, instanceId, leaseId, generation, now, now, "RESERVED", false, 0); commit(next); return new Fence(dimensionKey, instanceId, leaseId, generation);
    }

    public synchronized void activate(Fence fence, long now) {
        LeaseRecord r = match(fence); if (r.state() != State.RESERVED) throw new ProtocolException("INVALID_TRANSITION", r.state() + "->ACTIVE");
        commit(new LeaseRecord(r.dimensionKey(), State.ACTIVE, r.instanceId(), r.leaseId(), r.generation(), r.createdAt(), now, "ACTIVE", false, r.activeTasks()));
    }

    public synchronized boolean authorizeMutation(Fence fence) { LeaseRecord r = records.get(fence.dimensionKey()); return r != null && r.state() == State.ACTIVE && sameLease(r, fence); }

    public synchronized void heartbeat(Fence fence, long now) { LeaseRecord r = match(fence); if (r.state() != State.ACTIVE) throw new ProtocolException("NOT_ACTIVE", r.state().name()); commit(new LeaseRecord(r.dimensionKey(), r.state(), r.instanceId(), r.leaseId(), r.generation(), r.createdAt(), now, r.recoveryPhase(), r.cleanupVerified(), r.activeTasks())); }

    public synchronized void beginTask(Fence fence, long now) { LeaseRecord r = match(fence); if (r.state() != State.ACTIVE) throw new ProtocolException("NOT_ACTIVE", r.state().name()); if (now - r.lastHeartbeat() > 0 && r.lastHeartbeat() <= 0) throw new ProtocolException("CLOCK_INVALID", ""); commit(copy(r, r.state(), now, r.recoveryPhase(), r.cleanupVerified(), Math.addExact(r.activeTasks(), 1))); }

    /** A task started under this lease may drain while ACTIVE/RELEASING; stale generations/leases are always rejected. */
    public synchronized void completeTask(Fence fence, long now) { LeaseRecord r = records.get(fence.dimensionKey()); if (r == null || !sameLease(r, fence)) throw new ProtocolException("STALE_FENCE", ""); if (r.state() != State.ACTIVE && r.state() != State.RELEASING) throw new ProtocolException("TASK_NOT_DRAINABLE", r.state().name()); if (r.activeTasks() <= 0) throw new ProtocolException("TASK_COUNT_UNDERFLOW", ""); commit(copy(r, r.state(), now, r.recoveryPhase(), r.cleanupVerified(), r.activeTasks() - 1)); }

    /** Stop accepting new operations immediately; in-flight tasks still need explicit completion. */
    public synchronized void beginRelease(Fence fence, long now) { LeaseRecord r = match(fence); if (r.state() != State.ACTIVE) throw new ProtocolException("INVALID_TRANSITION", r.state() + "->RELEASING"); commit(copy(r, State.RELEASING, now, "RELEASING", false, r.activeTasks())); }

    public synchronized void beginReset(Fence fence, long now) { LeaseRecord r = records.get(fence.dimensionKey()); if (r == null || !sameLease(r, fence)) throw new ProtocolException("STALE_FENCE", ""); if (r.state() != State.RELEASING) throw new ProtocolException("INVALID_TRANSITION", r.state() + "->RESETTING"); if (r.activeTasks() != 0) throw new ProtocolException("TASK_DRAIN_PENDING", Integer.toString(r.activeTasks())); commit(copy(r, State.RESETTING, now, "RESET_STARTED", false, 0)); }

    public synchronized void verifyReset(Fence fence, long now) { LeaseRecord r = records.get(fence.dimensionKey()); if (r == null || !sameLease(r, fence)) throw new ProtocolException("STALE_FENCE", ""); if (r.state() != State.RESETTING) throw new ProtocolException("INVALID_TRANSITION", r.state() + "->VERIFY_RESET"); if (r.activeTasks() != 0) throw new ProtocolException("TASK_DRAIN_PENDING", Integer.toString(r.activeTasks())); commit(copy(r, State.RESETTING, now, "RESET_VERIFIED", true, 0)); }

    /** The only RESETTING->AVAILABLE edge requires verified cleanup and zero in-flight tasks; generation never decreases. */
    public synchronized void completeReset(Fence fence, long now) { LeaseRecord r = records.get(fence.dimensionKey()); if (r == null || !sameLease(r, fence)) throw new ProtocolException("STALE_FENCE", ""); if (r.state() != State.RESETTING) throw new ProtocolException("INVALID_TRANSITION", r.state() + "->AVAILABLE"); if (!r.cleanupVerified()) throw new ProtocolException("RESET_NOT_VERIFIED", ""); if (r.activeTasks() != 0) throw new ProtocolException("TASK_DRAIN_PENDING", Integer.toString(r.activeTasks())); commit(new LeaseRecord(r.dimensionKey(), State.AVAILABLE, null, null, r.generation(), r.createdAt(), now, "", false, 0)); }

    public synchronized boolean expireIfStale(String dimensionKey, long now, long timeoutNanos) { LeaseRecord r = get(dimensionKey); if (r.state() != State.ACTIVE || now - r.lastHeartbeat() <= timeoutNanos) return false; commit(copy(r, State.QUARANTINED, now, "LEASE_EXPIRED", false, r.activeTasks())); return true; }

    public synchronized void abnormalExit(String dimensionKey, long now) { LeaseRecord r = get(dimensionKey); if (r.state() == State.AVAILABLE) throw new ProtocolException("NOT_LEASED", dimensionKey); commit(copy(r, State.QUARANTINED, now, "ABNORMAL_EXIT", false, r.activeTasks())); }
    public synchronized void failReset(Fence fence, long now, String reason) { LeaseRecord r = records.get(fence.dimensionKey()); if (r == null || !sameLease(r, fence)) throw new ProtocolException("STALE_FENCE", ""); if (r.state() != State.RESETTING) throw new ProtocolException("NOT_RESETTING", r.state().name()); commit(copy(r, State.QUARANTINED, now, "RESET_FAILED:" + reason, false, r.activeTasks())); }

    private void quarantine(String dimensionKey, String phase, long now) { LeaseRecord r = records.get(dimensionKey); if (r != null && r.state() != State.AVAILABLE && r.state() != State.QUARANTINED) commit(copy(r, State.QUARANTINED, now, phase, false, r.activeTasks())); }

    public synchronized void beginRecovery(String dimensionKey, long now) { LeaseRecord r = get(dimensionKey); if (r.state() == State.RECOVERING) return; if (r.state() != State.QUARANTINED) throw new ProtocolException("NOT_QUARANTINED", r.state().name()); commit(copy(r, State.RECOVERING, now, "RECOVERY_STARTED", false, r.activeTasks())); }
    public synchronized void verifyRecovery(String dimensionKey, long now) { LeaseRecord r = get(dimensionKey); if (r.state() != State.RECOVERING) throw new ProtocolException("NOT_RECOVERING", r.state().name()); commit(copy(r, State.RECOVERING, now, "RECOVERY_VERIFIED", true, 0)); }
    public synchronized boolean completeRecovery(String dimensionKey, long now) { LeaseRecord r = get(dimensionKey); if (r.state() == State.AVAILABLE) return false; if (r.state() != State.RECOVERING) throw new ProtocolException("NOT_RECOVERING", r.state().name()); if (!r.cleanupVerified()) throw new ProtocolException("RECOVERY_NOT_VERIFIED", ""); if (r.activeTasks() != 0) throw new ProtocolException("TASK_DRAIN_PENDING", Integer.toString(r.activeTasks())); commit(new LeaseRecord(r.dimensionKey(), State.AVAILABLE, null, null, r.generation(), r.createdAt(), now, "", false, 0)); return true; }
    public synchronized void failRecovery(String dimensionKey, long now, String reason) { LeaseRecord r = get(dimensionKey); if (r.state() != State.RECOVERING) throw new ProtocolException("NOT_RECOVERING", r.state().name()); commit(copy(r, State.QUARANTINED, now, "RECOVERY_FAILED:" + reason, false, r.activeTasks())); }

    private LeaseRecord match(Fence fence) { LeaseRecord r = records.get(fence.dimensionKey()); if (r == null) throw new ProtocolException("DIMENSION_UNKNOWN", fence.dimensionKey()); if (!sameLease(r, fence)) throw new ProtocolException("STALE_FENCE", "expected generation=" + r.generation() + " lease=" + r.leaseId()); return r; }
    private static boolean sameLease(LeaseRecord r, Fence f) { return Objects.equals(r.leaseId(), f.leaseId()) && r.generation() == f.generation() && Objects.equals(r.instanceId(), f.instanceId()) && r.dimensionKey().equals(f.dimensionKey()); }
    private static LeaseRecord copy(LeaseRecord r, State state, long hb, String phase, boolean verified, int tasks) { return new LeaseRecord(r.dimensionKey(), state, r.instanceId(), r.leaseId(), r.generation(), r.createdAt(), hb, phase, verified, tasks); }
    private static void requireKey(String key) { if (key == null || !key.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")) throw new ProtocolException("DIMENSION_KEY_INVALID", String.valueOf(key)); }
    /** Write-ahead: journal append must succeed before in-memory authoritative state changes or caller receives a fence. */
    private void commit(LeaseRecord next) { try { journal.append(next); } catch (Exception e) { throw new ProtocolException("JOURNAL_COMMIT_FAILED", e.toString()); } records.put(next.dimensionKey(), next); }
}
