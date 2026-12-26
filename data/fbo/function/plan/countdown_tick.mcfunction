# rims:plan countdown_tick 钩子（非宏）：每 tick 由 rims:plan/tick 调用，仅整秒时更新 #signup 并播报。
execute unless score plan_mode rims_plan matches 1 run return 0
execute unless score #state fbo_state matches 2 run return 0
scoreboard players set #20 fbo_tmp 20
scoreboard players operation #signup_rem fbo_tmp = plan_timer rims_plan
scoreboard players operation #signup_rem fbo_tmp %= #20 fbo_tmp
execute unless score #signup_rem fbo_tmp matches 0 run return 0
scoreboard players operation #signup fbo_tmp = plan_timer rims_plan
scoreboard players operation #signup fbo_tmp /= #20 fbo_tmp
execute if score #signup fbo_tmp matches 50 run function fbo:lobby/signup_announce
execute if score #signup fbo_tmp matches 40 run function fbo:lobby/signup_announce
execute if score #signup fbo_tmp matches 30 run function fbo:lobby/signup_announce
execute if score #signup fbo_tmp matches 20 run function fbo:lobby/signup_announce
execute if score #signup fbo_tmp matches 10 run function fbo:lobby/signup_announce
execute if score #signup fbo_tmp matches 5 run function fbo:lobby/signup_announce
execute if score #signup fbo_tmp matches 4 run function fbo:lobby/signup_announce
execute if score #signup fbo_tmp matches 3 run function fbo:lobby/signup_announce
execute if score #signup fbo_tmp matches 2 run function fbo:lobby/signup_announce
execute if score #signup fbo_tmp matches 1 run function fbo:lobby/signup_announce
