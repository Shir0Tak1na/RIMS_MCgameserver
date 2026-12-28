# 入场钩子（PUBB）：mode 2 直开；mode 1 校验报名人数后仅把报名者转为参赛者
execute if score plan_mode rims_plan matches 2 run function pubb:plan/enter_direct
execute if score plan_mode rims_plan matches 2 run return 0
execute unless score plan_mode rims_plan matches 1 run return 0
function pubb:signup/limits
function rims:signup/admit_check
execute if score plan_reject rims_plan matches 1 run return 0
# 防御性校验：若 state 已偏离建图完成态（2），勿提前消费报名或留下孤立的 pubb_participant
execute unless score state rims_game matches 2 run scoreboard players set plan_reject rims_plan 1
execute unless score state rims_game matches 2 run return 0
execute as @a[tag=rims_signup_pending,scores={rims_signup_game=1}] run function pubb:plan/admit_player
function pubb:game/lobby_go
tag @a remove pubb_roster
