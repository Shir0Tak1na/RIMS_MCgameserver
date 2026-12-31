package io.github.shir0tak1na.rims.spike.rules;

import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

/** Pure Java reference policy for one global boolean rule. No world or file access. */
public final class GlobalRuleArbiter {
    public enum State { ACTIVE, DRIFTED }
    public enum Action { APPLY_TARGET, SHARED, SHARED_IDEMPOTENT, CONFLICT_REJECTED, DRIFT_REPORTED, RELEASED_STILL_HELD, RESTORE_ORIGINAL, CLEARED_ALREADY_ORIGINAL, NOT_HELD, NO_RECORD, DRIFT_LOCKED }
    public record Snapshot(String rule, boolean original, boolean target, Set<String> holders, State state) {
        public Snapshot { holders = Collections.unmodifiableSet(new LinkedHashSet<>(holders)); }
    }
    private final String rule;
    private Snapshot record;

    public GlobalRuleArbiter(String rule) { if (rule == null || rule.isBlank()) throw new IllegalArgumentException("RULE_INVALID"); this.rule = rule; }
    public Snapshot record() { return record; }
    public boolean hasRecord() { return record != null; }

    public static Snapshot restored(String rule, boolean original, boolean target, Set<String> holders, State state) { return new Snapshot(rule, original, target, holders, state); }
    public void installRestored(Snapshot snapshot) { if (record != null) throw new IllegalStateException("RECORD_EXISTS"); record = snapshot; }

    public Action acquire(String holder, boolean desired, boolean actual) {
        if (holder == null || holder.isBlank()) throw new IllegalArgumentException("HOLDER_INVALID");
        if (record == null) { record = new Snapshot(rule, actual, desired, Set.of(holder), State.ACTIVE); return desired == actual ? Action.SHARED : Action.APPLY_TARGET; }
        if (record.state == State.ACTIVE && actual != record.target) { markDrift(); return Action.DRIFT_REPORTED; }
        if (record.state == State.DRIFTED) return Action.DRIFT_LOCKED;
        if (desired != record.target) return Action.CONFLICT_REJECTED;
        if (record.holders.contains(holder)) return Action.SHARED_IDEMPOTENT;
        LinkedHashSet<String> holders = new LinkedHashSet<>(record.holders); holders.add(holder);
        record = new Snapshot(rule, record.original, record.target, holders, State.ACTIVE); return Action.SHARED;
    }

    public Action release(String holder, boolean actual) {
        if (holder == null || holder.isBlank()) throw new IllegalArgumentException("HOLDER_INVALID");
        if (record == null) return Action.NO_RECORD;
        if (record.state == State.DRIFTED) return Action.DRIFT_LOCKED;
        if (actual != record.target) { markDrift(); return Action.DRIFT_REPORTED; }
        if (!record.holders.contains(holder)) return Action.NOT_HELD;
        LinkedHashSet<String> holders = new LinkedHashSet<>(record.holders); holders.remove(holder);
        if (!holders.isEmpty()) { record = new Snapshot(rule, record.original, record.target, holders, State.ACTIVE); return Action.RELEASED_STILL_HELD; }
        boolean original = record.original; record = null; return original == actual ? Action.CLEARED_ALREADY_ORIGINAL : Action.RESTORE_ORIGINAL;
    }

    public Action inspect(boolean actual) {
        if (record == null) return Action.NO_RECORD;
        if (record.state == State.DRIFTED) return Action.DRIFT_LOCKED;
        if (actual != record.target) { markDrift(); return Action.DRIFT_REPORTED; }
        return Action.SHARED;
    }

    public boolean acknowledgeDrift() { if (record == null || record.state != State.DRIFTED) return false; record = null; return true; }
    /** Recovery is intentionally conservative: only restore when persisted original/target bracket actual; unknown actual is locked and preserved. */
    public Action recover(boolean actual) {
        if (record == null) return Action.NO_RECORD;
        if (actual == record.target) { boolean original = record.original; record = null; return original == actual ? Action.CLEARED_ALREADY_ORIGINAL : Action.RESTORE_ORIGINAL; }
        if (actual == record.original) { record = null; return Action.CLEARED_ALREADY_ORIGINAL; }
        markDrift(); return Action.DRIFT_REPORTED;
    }
    private void markDrift() { record = new Snapshot(record.rule, record.original, record.target, record.holders, State.DRIFTED); }
}
