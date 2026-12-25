# rims:plan countdown_tick 钩子（非宏）：整秒更新 #signup 并播报提醒。
execute unless score #state duel_state matches 1 run return 0
scoreboard players set #20 duel_tmp 20
scoreboard players operation #rem duel_tmp = plan_timer rims_plan
scoreboard players operation #rem duel_tmp %= #20 duel_tmp
execute unless score #rem duel_tmp matches 0 run return 0
scoreboard players operation #signup duel_tmp = plan_timer rims_plan
scoreboard players operation #signup duel_tmp /= #20 duel_tmp
execute if score #signup duel_tmp matches 30 run function duel:lobby/signup_announce
execute if score #signup duel_tmp matches 10 run function duel:lobby/signup_announce
execute if score #signup duel_tmp matches 5 run function duel:lobby/signup_announce
execute if score #signup duel_tmp matches 4 run function duel:lobby/signup_announce
execute if score #signup duel_tmp matches 3 run function duel:lobby/signup_announce
execute if score #signup duel_tmp matches 2 run function duel:lobby/signup_announce
execute if score #signup duel_tmp matches 1 run function duel:lobby/signup_announce
