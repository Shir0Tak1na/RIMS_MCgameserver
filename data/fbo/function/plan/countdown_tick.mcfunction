# rims:plan countdown_tick 钩子（非宏）：每 tick 由 rims:plan/tick 调用，仅整秒时更新 #signup 快照并走统一倒计时播报。
execute unless score plan_mode rims_plan matches 1 run return 0
execute unless score #state fbo_state matches 2 run return 0
scoreboard players set #20 fbo_tmp 20
scoreboard players operation #signup fbo_tmp = plan_timer rims_plan
scoreboard players operation #signup fbo_tmp /= #20 fbo_tmp
function fbo:signup/limits
function rims:signup/tick
