package cn.rims.core.plan;

import cn.rims.core.game.GameId;

public final class PlanContext {
    private final GameId gameId;
    private final PlanMode mode;
    private final boolean parallel;
    private int totalTicks;
    private int remainingTicks;
    private final int holdMax;
    private final boolean force;

    private PlanPhase phase = PlanPhase.ADMIT;
    private boolean ready = false;
    private int holdTicks = 0;
    private boolean holdStop = false;
    private boolean rejected = false;
    private boolean abortSilent = false;
    private int phaseAgeTicks = 0;
    private boolean everHadSignup = false;

    public PlanContext(PlanRequest request) {
        this.gameId = request.gameId();
        this.mode = request.mode();
        this.parallel = request.parallel();
        this.totalTicks = Math.max(0, request.ticks());
        this.remainingTicks = this.totalTicks;
        this.holdMax = Math.max(0, request.holdMax());
        this.force = request.force();
    }

    public GameId gameId() {
        return gameId;
    }

    public PlanMode mode() {
        return mode;
    }

    public boolean isSignupMode() {
        return mode == PlanMode.SIGNUP;
    }

    public boolean parallel() {
        return parallel;
    }

    public int totalTicks() {
        return totalTicks;
    }

    public void setTotalTicks(int ticks) {
        this.totalTicks = Math.max(0, ticks);
        this.remainingTicks = this.totalTicks;
    }

    public int remainingTicks() {
        return remainingTicks;
    }

    public void decrementRemainingTicks() {
        if (remainingTicks > 0) {
            remainingTicks--;
        }
    }

    public int holdMax() {
        return holdMax;
    }

    public boolean force() {
        return force;
    }

    public PlanPhase phase() {
        return phase;
    }

    public void setPhase(PlanPhase nextPhase) {
        if (this.phase != nextPhase) {
            this.phase = nextPhase;
            this.phaseAgeTicks = 0;
        }
    }

    public boolean isReady() {
        return ready;
    }

    public void markReady() {
        this.ready = true;
    }

    public int holdTicks() {
        return holdTicks;
    }

    public void incrementHoldTicks() {
        this.holdTicks++;
    }

    public boolean isHoldStop() {
        return holdStop;
    }

    public void setHoldStop(boolean holdStop) {
        this.holdStop = holdStop;
    }

    public boolean isRejected() {
        return rejected;
    }

    public void reject(boolean silent) {
        this.rejected = true;
        this.abortSilent = silent;
    }

    public boolean isAbortSilent() {
        return abortSilent;
    }

    public int phaseAgeTicks() {
        return phaseAgeTicks;
    }

    public void incrementPhaseAge() {
        this.phaseAgeTicks++;
    }

    public boolean everHadSignup() {
        return everHadSignup;
    }

    public void markHadSignup() {
        this.everHadSignup = true;
    }
}
