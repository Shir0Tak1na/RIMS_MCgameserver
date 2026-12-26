# 倒计时显示钩子（PUBB）：由 rims:plan 逐 tick 调用；镜像到 lobby_time 供 status/diag 读取
function pubb:signup/limits
function rims:signup/tick
scoreboard players operation lobby_time rims_game = plan_timer rims_plan
