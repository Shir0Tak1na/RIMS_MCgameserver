# rims:plan enter 钩子（非宏）：统一报名人数校验（只看正常单挑位，观战位不计入 min/max）；不足 2 人静默取消并保留候场名单，满 2 人开打。
execute unless score #build_ok duel_tmp matches 1 run scoreboard players set plan_reject rims_plan 1
execute unless score #build_ok duel_tmp matches 1 run return 0
scoreboard players set #signup duel_tmp 0
function duel:signup/limits
function rims:signup/admit_check
execute if score plan_reject rims_plan matches 1 run return 0
function duel:game/start
