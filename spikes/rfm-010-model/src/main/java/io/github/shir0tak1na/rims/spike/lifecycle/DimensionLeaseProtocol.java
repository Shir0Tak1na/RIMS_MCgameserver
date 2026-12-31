package io.github.shir0tak1na.rims.spike.lifecycle;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Pure-Java protocol reference model for ADR-REV-002 v2 review. No Minecraft, filesystem or production durability claim. */
public final class DimensionLeaseProtocol {
    public static final int RECORD_VERSION = 1;
    public enum State { AVAILABLE, RESERVED, ACTIVE, RELEASING, RESETTING, QUARANTINED, RECOVERING }
    public record Fence(String dimensionKey, String instanceId, UUID leaseId, long generation) {}
    public record LeaseRecord(int formatVersion, String dimensionKey, State state, String instanceId, UUID leaseId, long generation, long createdAt, long lastHeartbeat, long lastTaskActivity, String recoveryPhase, boolean cleanupVerified, int activeTasks) {}
    @FunctionalInterface public interface Mutation<T> { T run() throws Exception; }
    /** Contract: append must durably commit and fsync a complete record before returning; torn/unknown/corrupt tails must fail closed. Only InMemory test doubles exist here. */
    public interface Journal { void append(LeaseRecord record) throws Exception; }
    public static final class ProtocolException extends IllegalStateException { public final String code; ProtocolException(String code, String detail) { super(code + (detail == null || detail.isBlank() ? "" : " " + detail)); this.code = code; } }

    private final Journal journal;
    private final Map<String, LeaseRecord> records = new LinkedHashMap<>();
    private final Set<UUID> issuedLeaseIds = new HashSet<>();
    private boolean poisoned;

    public DimensionLeaseProtocol(Journal journal) { this.journal = Objects.requireNonNull(journal, "journal"); }

    /** Accepts one committed current record per dimension only. Duplicate/corrupt/unknown records poison the whole pool; no last-write-wins. */
    public synchronized void recoverOnStartup(Collection<LeaseRecord> persisted) {
        List<LeaseRecord> snapshot = List.copyOf(persisted);
        LinkedHashMap<String, LeaseRecord> validated = new LinkedHashMap<>();
        Set<UUID> ids = new HashSet<>();
        try {
            for (LeaseRecord r : snapshot) { validatePersisted(r); if (validated.putIfAbsent(r.dimensionKey(), r) != null) throw new ProtocolException("RECOVERY_DUPLICATE_DIMENSION", r.dimensionKey()); if (r.leaseId() != null && !ids.add(r.leaseId())) throw new ProtocolException("RECOVERY_DUPLICATE_LEASE_ID", r.leaseId().toString()); }
        } catch (RuntimeException e) { poisoned = true; records.clear(); issuedLeaseIds.clear(); throw e; }
        records.clear(); records.putAll(validated); issuedLeaseIds.clear(); issuedLeaseIds.addAll(ids); poisoned = false;
        for (LeaseRecord r : List.copyOf(records.values())) if (r.state() != State.AVAILABLE) quarantine(r.dimensionKey(), "CRASH_RECOVERY_REQUIRED", r.lastHeartbeat());
    }

    private static void validatePersisted(LeaseRecord r) {
        if (r == null || r.formatVersion() != RECORD_VERSION) throw new ProtocolException("RECOVERY_FORMAT_UNSUPPORTED", String.valueOf(r == null ? null : r.formatVersion()));
        requireKey(r.dimensionKey()); if (r.state() == null) throw new ProtocolException("RECOVERY_STATE_INVALID", r.dimensionKey());
        if (r.generation() < 0 || r.createdAt() < 0 || r.lastHeartbeat() < 0 || r.lastTaskActivity() < 0 || r.activeTasks() < 0 || r.recoveryPhase() == null) throw new ProtocolException("RECOVERY_FIELD_INVALID", r.dimensionKey());
        if (r.lastHeartbeat() < r.createdAt() || r.lastTaskActivity() < r.createdAt()) throw new ProtocolException("RECOVERY_TIME_INVALID", r.dimensionKey());
        if (r.state() == State.AVAILABLE) { if (r.instanceId() != null || r.leaseId() != null || r.activeTasks() != 0 || r.cleanupVerified()) throw new ProtocolException("RECOVERY_AVAILABLE_DIRTY", r.dimensionKey()); }
        else if (r.instanceId() == null || r.instanceId().isBlank() || r.leaseId() == null || r.generation() < 1) throw new ProtocolException("RECOVERY_LEASE_INVALID", r.dimensionKey());
    }

    public synchronized LeaseRecord provision(String dimensionKey, long now) { requireReady(); requireKey(dimensionKey); requireTime(now); if (records.containsKey(dimensionKey)) throw new ProtocolException("DIMENSION_EXISTS", dimensionKey); LeaseRecord r = new LeaseRecord(RECORD_VERSION, dimensionKey, State.AVAILABLE, null, null, 0, now, now, now, "", false, 0); commit(r); return r; }
    public synchronized LeaseRecord get(String dimensionKey) { requireReady(); LeaseRecord r = records.get(dimensionKey); if (r == null) throw new ProtocolException("DIMENSION_UNKNOWN", dimensionKey); return r; }

    public synchronized Fence reserve(String dimensionKey, String instanceId, long now) {
        requireReady(); requireKey(dimensionKey); requireTime(now); if (instanceId == null || instanceId.isBlank()) throw new ProtocolException("INSTANCE_INVALID", "");
        LeaseRecord r = get(dimensionKey); requireNotBefore(now, Math.max(r.lastHeartbeat(), r.lastTaskActivity())); if (r.state() != State.AVAILABLE) throw new ProtocolException("NOT_AVAILABLE", r.state().name());
        long generation = Math.addExact(r.generation(), 1); UUID leaseId; do { leaseId = UUID.randomUUID(); } while (!issuedLeaseIds.add(leaseId));
        LeaseRecord next = new LeaseRecord(RECORD_VERSION, dimensionKey, State.RESERVED, instanceId, leaseId, generation, now, now, now, "RESERVED", false, 0);
        try { commit(next); } catch (RuntimeException e) { issuedLeaseIds.remove(leaseId); throw e; } return new Fence(dimensionKey, instanceId, leaseId, generation);
    }

    public synchronized void activate(Fence fence, long now) { LeaseRecord r = match(fence); requireNotBefore(now, latestActivity(r)); if (r.state() != State.RESERVED) throw new ProtocolException("INVALID_TRANSITION", r.state() + "->ACTIVE"); commit(copy(r, State.ACTIVE, now, now, "ACTIVE", false, r.activeTasks())); }

    /** Authorization and mutation are one synchronized linearization boundary. A release/recovery cannot interleave after check and before operation. Real MC adapters must run on Server thread mailbox, never hold a Java lock across tick work. */
    public synchronized <T> T executeMutation(Fence fence, Mutation<T> operation) {
        requireReady(); Objects.requireNonNull(operation, "operation"); LeaseRecord r = records.get(fence.dimensionKey());
        if (r == null || !sameLease(r, fence)) throw new ProtocolException("STALE_FENCE", fence.dimensionKey());
        if (r.state() != State.ACTIVE) throw new ProtocolException("NOT_ACTIVE", r.state().name());
        try { return operation.run(); } catch (RuntimeException e) { throw e; } catch (Exception e) { throw new ProtocolException("MUTATION_FAILED", e.toString()); }
    }

    /** Only health time changes. */
    public synchronized void heartbeat(Fence fence, long now) { LeaseRecord r = match(fence); requireNotBefore(now, latestActivity(r)); if (r.state() != State.ACTIVE) throw new ProtocolException("NOT_ACTIVE", r.state().name()); commit(copy(r, State.ACTIVE, now, r.lastTaskActivity(), r.recoveryPhase(), r.cleanupVerified(), r.activeTasks())); }

    /** Starts one in-flight task without refreshing heartbeat. */
    public synchronized void beginTask(Fence fence, long now) { LeaseRecord r = match(fence); requireNotBefore(now, latestActivity(r)); if (r.state() != State.ACTIVE) throw new ProtocolException("NOT_ACTIVE", r.state().name()); commit(copy(r, State.ACTIVE, r.lastHeartbeat(), now, r.recoveryPhase(), r.cleanupVerified(), Math.addExact(r.activeTasks(), 1))); }

    /** Normal completion/acknowledgement of a task launched by this lease while ACTIVE or draining in RELEASING. */
    public synchronized void completeTask(Fence fence, long now) { LeaseRecord r = records.get(fence.dimensionKey()); if (r == null || !sameLease(r, fence)) throw new ProtocolException("STALE_FENCE", ""); requireNotBefore(now, latestActivity(r)); if (r.state() != State.ACTIVE && r.state() != State.RELEASING) throw new ProtocolException("TASK_NOT_DRAINABLE", r.state().name()); decrement(r, now); }

    /** Out-of-band proof that an old task actually stopped/finishe cleanup while QUARANTINED/RECOVERING; bookkeeping only, never authorizes writes. */
    public synchronized void acknowledgeTaskTermination(Fence oldFence, long now) { LeaseRecord r = records.get(oldFence.dimensionKey()); if (r == null || !sameLease(r, oldFence)) throw new ProtocolException("STALE_FENCE", ""); requireNotBefore(now, latestActivity(r)); if (r.state() != State.QUARANTINED && r.state() != State.RECOVERING) throw new ProtocolException("TASK_ACK_NOT_ALLOWED", r.state().name()); decrement(r, now); }
    private void decrement(LeaseRecord r, long now) { if (r.activeTasks() <= 0) throw new ProtocolException("TASK_COUNT_UNDERFLOW", ""); commit(copy(r, r.state(), r.lastHeartbeat(), now, r.recoveryPhase(), r.cleanupVerified(), r.activeTasks() - 1)); }

    public synchronized void beginRelease(Fence fence, long now) { LeaseRecord r = match(fence); requireNotBefore(now, latestActivity(r)); if (r.state() != State.ACTIVE) throw new ProtocolException("INVALID_TRANSITION", r.state() + "->RELEASING"); commit(copy(r, State.RELEASING, now, now, "RELEASING", false, r.activeTasks())); }
    public synchronized void beginReset(Fence fence, long now) { LeaseRecord r = records.get(fence.dimensionKey()); if (r == null || !sameLease(r, fence)) throw new ProtocolException("STALE_FENCE", ""); requireNotBefore(now, latestActivity(r)); if (r.state() != State.RELEASING) throw new ProtocolException("INVALID_TRANSITION", r.state() + "->RESETTING"); requireNoTasks(r); commit(copy(r, State.RESETTING, now, now, "RESET_STARTED", false, 0)); }
    public synchronized void verifyReset(Fence fence, long now) { LeaseRecord r = records.get(fence.dimensionKey()); if (r == null || !sameLease(r, fence)) throw new ProtocolException("STALE_FENCE", ""); requireNotBefore(now, latestActivity(r)); if (r.state() != State.RESETTING) throw new ProtocolException("INVALID_TRANSITION", r.state() + "->VERIFY_RESET"); requireNoTasks(r); commit(copy(r, State.RESETTING, now, now, "RESET_VERIFIED", true, 0)); }
    public synchronized void completeReset(Fence fence, long now) { LeaseRecord r = records.get(fence.dimensionKey()); if (r == null || !sameLease(r, fence)) throw new ProtocolException("STALE_FENCE", ""); requireNotBefore(now, latestActivity(r)); if (r.state() != State.RESETTING) throw new ProtocolException("INVALID_TRANSITION", r.state() + "->AVAILABLE"); if (!r.cleanupVerified()) throw new ProtocolException("RESET_NOT_VERIFIED", ""); requireNoTasks(r); commit(new LeaseRecord(RECORD_VERSION, r.dimensionKey(), State.AVAILABLE, null, null, r.generation(), r.createdAt(), now, now, "", false, 0)); }

    /** timeoutNanos uses caller-supplied monotonic nanoseconds (System.nanoTime domain), never wall-clock. */
    public synchronized boolean expireIfStale(String dimensionKey, long nowNanos, long timeoutNanos) { LeaseRecord r = get(dimensionKey); requireTime(nowNanos); if (timeoutNanos < 0) throw new ProtocolException("TIMEOUT_INVALID", Long.toString(timeoutNanos)); requireNotBefore(nowNanos, latestActivity(r)); long elapsed; try { elapsed = Math.subtractExact(nowNanos, r.lastHeartbeat()); } catch (ArithmeticException e) { throw new ProtocolException("CLOCK_OVERFLOW", ""); } if (r.state() != State.ACTIVE || elapsed <= timeoutNanos) return false; commit(copy(r, State.QUARANTINED, r.lastHeartbeat(), nowNanos, "LEASE_EXPIRED", false, r.activeTasks())); return true; }

    public synchronized void abnormalExit(String dimensionKey, long now) { LeaseRecord r = get(dimensionKey); requireNotBefore(now, latestActivity(r)); if (r.state() == State.AVAILABLE) throw new ProtocolException("NOT_LEASED", dimensionKey); commit(copy(r, State.QUARANTINED, r.lastHeartbeat(), now, "ABNORMAL_EXIT", false, r.activeTasks())); }
    public synchronized void failReset(Fence fence, long now, String reason) { LeaseRecord r = records.get(fence.dimensionKey()); if (r == null || !sameLease(r, fence)) throw new ProtocolException("STALE_FENCE", ""); requireNotBefore(now, latestActivity(r)); if (r.state() != State.RESETTING) throw new ProtocolException("NOT_RESETTING", r.state().name()); commit(copy(r, State.QUARANTINED, r.lastHeartbeat(), now, "RESET_FAILED:" + reason, false, r.activeTasks())); }
    private void quarantine(String dimensionKey, String phase, long now) { LeaseRecord r = records.get(dimensionKey); if (r != null && r.state() != State.AVAILABLE && r.state() != State.QUARANTINED) commit(copy(r, State.QUARANTINED, r.lastHeartbeat(), Math.max(r.lastTaskActivity(), now), phase, false, r.activeTasks())); }

    public synchronized void beginRecovery(String dimensionKey, long now) { LeaseRecord r = get(dimensionKey); requireNotBefore(now, latestActivity(r)); if (r.state() == State.RECOVERING) return; if (r.state() != State.QUARANTINED) throw new ProtocolException("NOT_QUARANTINED", r.state().name()); commit(copy(r, State.RECOVERING, r.lastHeartbeat(), now, "RECOVERY_STARTED", false, r.activeTasks())); }
    /** Sets verification only when every old task has been explicitly acknowledged terminated; never resets the counter itself. */
    public synchronized void verifyRecovery(String dimensionKey, long now) { LeaseRecord r = get(dimensionKey); requireNotBefore(now, latestActivity(r)); if (r.state() != State.RECOVERING) throw new ProtocolException("NOT_RECOVERING", r.state().name()); requireNoTasks(r); if (r.cleanupVerified()) return; commit(copy(r, State.RECOVERING, r.lastHeartbeat(), now, "RECOVERY_VERIFIED", true, 0)); }
    public synchronized boolean completeRecovery(String dimensionKey, long now) { LeaseRecord r = get(dimensionKey); requireNotBefore(now, latestActivity(r)); if (r.state() == State.AVAILABLE) return false; if (r.state() != State.RECOVERING) throw new ProtocolException("NOT_RECOVERING", r.state().name()); if (!r.cleanupVerified()) throw new ProtocolException("RECOVERY_NOT_VERIFIED", ""); requireNoTasks(r); commit(new LeaseRecord(RECORD_VERSION, r.dimensionKey(), State.AVAILABLE, null, null, r.generation(), r.createdAt(), now, now, "", false, 0)); return true; }
    public synchronized void failRecovery(String dimensionKey, long now, String reason) { LeaseRecord r = get(dimensionKey); requireNotBefore(now, latestActivity(r)); if (r.state() != State.RECOVERING) throw new ProtocolException("NOT_RECOVERING", r.state().name()); commit(copy(r, State.QUARANTINED, r.lastHeartbeat(), now, "RECOVERY_FAILED:" + reason, false, r.activeTasks())); }

    private LeaseRecord match(Fence fence) { LeaseRecord r = records.get(fence.dimensionKey()); if (r == null) throw new ProtocolException("DIMENSION_UNKNOWN", fence.dimensionKey()); if (!sameLease(r, fence)) throw new ProtocolException("STALE_FENCE", "expected generation=" + r.generation() + " lease=" + r.leaseId()); return r; }
    private static boolean sameLease(LeaseRecord r, Fence f) { return Objects.equals(r.leaseId(), f.leaseId()) && r.generation() == f.generation() && Objects.equals(r.instanceId(), f.instanceId()) && r.dimensionKey().equals(f.dimensionKey()); }
    private static LeaseRecord copy(LeaseRecord r, State state, long hb, long task, String phase, boolean verified, int tasks) { return new LeaseRecord(RECORD_VERSION, r.dimensionKey(), state, r.instanceId(), r.leaseId(), r.generation(), r.createdAt(), hb, task, phase, verified, tasks); }
    private static long latestActivity(LeaseRecord r) { return Math.max(r.lastHeartbeat(), r.lastTaskActivity()); }
    private static void requireNoTasks(LeaseRecord r) { if (r.activeTasks() != 0) throw new ProtocolException("TASK_DRAIN_PENDING", Integer.toString(r.activeTasks())); }
    private static void requireTime(long now) { if (now < 0) throw new ProtocolException("CLOCK_INVALID", Long.toString(now)); }
    private static void requireNotBefore(long now, long previous) { requireTime(now); if (now < previous) throw new ProtocolException("CLOCK_REGRESSION", "now=" + now + " previous=" + previous); }
    private static void requireKey(String key) { if (key == null || !key.matches("[a-z0-9_.-]+:[a-z0-9_./-]+")) throw new ProtocolException("DIMENSION_KEY_INVALID", String.valueOf(key)); }
    private void requireReady() { if (poisoned) throw new ProtocolException("RECOVERY_SNAPSHOT_INVALID", "pool poisoned; manual quarantine required"); }
    /** Write-ahead commit: journal append succeeds before authoritative memory changes (or caller receives fence). */
    private void commit(LeaseRecord next) { try { journal.append(next); } catch (Exception e) { throw new ProtocolException("JOURNAL_COMMIT_FAILED", e.toString()); } records.put(next.dimensionKey(), next); }
}
