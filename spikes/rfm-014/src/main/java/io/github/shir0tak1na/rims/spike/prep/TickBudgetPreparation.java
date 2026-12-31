package io.github.shir0tak1na.rims.spike.prep;

/** Pure-Java cancellable state machine for tick-budgeted preparation; does no I/O or world access. */
public final class TickBudgetPreparation {
    public enum State { READY, RUNNING, COMPLETED, CANCELLED, FAILED }
    public record Progress(State state, int completed, int total, int appliedThisTick) {
        public boolean terminal() { return state == State.COMPLETED || state == State.CANCELLED || state == State.FAILED; }
    }

    private final String taskId;
    private final int totalUnits;
    private final int budgetPerTick;
    private final int failAtUnit;
    private State state = State.READY;
    private int completed;
    private int ticks;
    private int maxAppliedInTick;
    private String failureCode;

    public TickBudgetPreparation(String taskId, int totalUnits, int budgetPerTick, int failAtUnit) {
        if (taskId == null || taskId.isBlank()) throw new IllegalArgumentException("TASK_ID_INVALID");
        if (totalUnits <= 0 || totalUnits > 100_000) throw new IllegalArgumentException("TOTAL_UNITS_INVALID");
        if (budgetPerTick <= 0 || budgetPerTick > 10_000) throw new IllegalArgumentException("TICK_BUDGET_INVALID");
        if (failAtUnit < -1 || failAtUnit >= totalUnits) throw new IllegalArgumentException("FAIL_AT_UNIT_INVALID");
        this.taskId = taskId; this.totalUnits = totalUnits; this.budgetPerTick = budgetPerTick; this.failAtUnit = failAtUnit;
    }

    /** Advances at most budgetPerTick units. Injected failure is checked before the next unit is applied. */
    public Progress advanceOneTick() {
        if (state == State.READY) state = State.RUNNING;
        if (state != State.RUNNING) return new Progress(state, completed, totalUnits, 0);
        int start = completed;
        while (completed < totalUnits && completed - start < budgetPerTick) {
            if (completed == failAtUnit) { state = State.FAILED; failureCode = "INJECTED_FAILURE_AT_UNIT_" + completed; break; }
            completed++;
        }
        int applied = completed - start;
        ticks++;
        if (applied > maxAppliedInTick) maxAppliedInTick = applied;
        if (state == State.RUNNING && completed == totalUnits) state = State.COMPLETED;
        return new Progress(state, completed, totalUnits, applied);
    }

    public boolean cancel() {
        if (isTerminal()) return false;
        state = State.CANCELLED; return true;
    }

    /** Fails an active task externally (for example an I/O error) without applying additional units. */
    public boolean fail(String code) {
        if (isTerminal()) return false;
        if (code == null || code.isBlank()) throw new IllegalArgumentException("FAILURE_CODE_INVALID");
        state = State.FAILED; failureCode = code; return true;
    }

    public boolean isTerminal() { return state == State.COMPLETED || state == State.CANCELLED || state == State.FAILED; }
    public String taskId() { return taskId; }
    public int totalUnits() { return totalUnits; }
    public int budgetPerTick() { return budgetPerTick; }
    public State state() { return state; }
    public int completed() { return completed; }
    public int ticks() { return ticks; }
    public int maxAppliedInTick() { return maxAppliedInTick; }
    public String failureCode() { return failureCode; }
}
