# 短入口：中止并归位（等价于 pubb:game/stop）
function pubb:game/stop
# 中止即释放开场计划槽（防止大厅/建图阶段的计划卡住下一个开局）
function rims:plan/release
