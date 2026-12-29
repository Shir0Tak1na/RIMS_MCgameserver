# rims:plan countdown_tick 钩子（非宏）：更新 #signup 并交给统一报名模块负责整秒播报。
execute unless score #state duel_state matches 1 run return 0
scoreboard players set #20 duel_tmp 20
scoreboard players operation #signup duel_tmp = plan_timer rims_plan
scoreboard players operation #signup duel_tmp /= #20 duel_tmp
function duel:signup/limits
function rims:signup/tick
