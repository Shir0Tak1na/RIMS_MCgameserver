# 玩家入口：大厅开局 —— 交给通用开场计划管理器（rims:plan）
# 想跳过等待直接开： /function pubb:game/run
# 互斥、倒计时、建图门禁、建图失败处理都在 rims:plan；PUBB 只提供各阶段钩子（pubb:plan/*）
scoreboard players set req_game rims_plan 1
scoreboard players set req_mode rims_plan 1
scoreboard players set req_parallel rims_plan 1
scoreboard players set req_ticks rims_plan 1200
scoreboard players set req_hold_max rims_plan 400
scoreboard players set req_force rims_plan 1
function rims:plan/open
