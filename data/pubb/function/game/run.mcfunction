# ============================================================
# 一键开局（跳过大厅）：清场 → 重建地图 → 空投进场 → 四个缩圈阶段 → 终局 → 归位
# 用法： /function pubb:game/run
# 再次执行 = 强制重开：req_force=1 只允许顶掉「PUBB 自己」正在进行的一局；
#   战桥 / 派对在跑仍然拒绝（互斥由 rims:plan 统一判定）。
# 开场排程同样交给通用开场计划管理器（rims:plan），mode 2 = 不倒数、地图就绪即入场。
# 想在半路停掉： /function pubb:stop
# 想看现在跑到哪了： /function pubb:game/status（含计划阶段）
# ============================================================
scoreboard players set req_game rims_plan 1
scoreboard players set req_mode rims_plan 2
scoreboard players set req_parallel rims_plan 0
scoreboard players set req_ticks rims_plan 0
scoreboard players set req_hold_max rims_plan 0
scoreboard players set req_force rims_plan 1
function rims:plan/open
