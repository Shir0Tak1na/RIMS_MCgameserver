package cn.rims.core.plan;

public enum PlanMode {
    /** mode 1：正常报名 / 大厅倒计时 */
    SIGNUP(1),
    /** mode 2：立即发车 / 管理员调试直开 */
    DIRECT(2);

    private final int code;

    PlanMode(int code) {
        this.code = code;
    }

    public int code() {
        return code;
    }
}
