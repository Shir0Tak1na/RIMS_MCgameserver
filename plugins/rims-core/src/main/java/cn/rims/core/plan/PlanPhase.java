package cn.rims.core.plan;

public enum PlanPhase {
    IDLE(0, "空闲"),
    ADMIT(1, "受理"),
    BUILD(2, "备场"),
    COUNTDOWN(3, "倒计时"),
    ENTER(4, "入场"),
    HOLD(5, "等场地");

    private final int code;
    private final String label;

    PlanPhase(int code, String label) {
        this.code = code;
        this.label = label;
    }

    public int code() {
        return code;
    }

    public String label() {
        return label;
    }

    public boolean isActive() {
        return this != IDLE;
    }
}
