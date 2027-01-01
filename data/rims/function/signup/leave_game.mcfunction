# 退出当前 #game 的报名候场（各玩法的 leave 入口先写 limits 再调用）
execute unless entity @s[type=minecraft:player] run return 0
execute unless entity @s[tag=rims_signup_pending] run tellraw @s {"text":"[RIMS] 你不在报名候场名单里。","color":"gray"}
execute unless entity @s[tag=rims_signup_pending] run return 0
execute unless score @s rims_signup_game = #game rims_signup run tellraw @s {"text":"[RIMS] 你不在该玩法的报名候场名单里。","color":"gray"}
execute unless score @s rims_signup_game = #game rims_signup run return 0
scoreboard players operation #leave_game rims_signup = @s rims_signup_game
scoreboard players operation #leave_role rims_signup = @s rims_signup_role
tag @s remove rims_signup_pending
scoreboard players reset @s rims_signup_game
scoreboard players reset @s rims_signup_role
tellraw @s [{"text":"[RIMS] ","color":"gold","bold":true},{"text":"已退出报名候场。","color":"yellow"}]
scoreboard players operation #saved_game rims_signup = #game rims_signup
scoreboard players operation #game rims_signup = #leave_game rims_signup
function rims:signup/count
execute if score plan_phase rims_plan matches 2..5 if score plan_game rims_plan = #game rims_signup if score #leave_role rims_signup matches 1 run tellraw @a [{"text":"[RIMS] ","color":"gold","bold":true},{"selector":"@s","color":"yellow"},{"text":" 已退出报名，当前共 ","color":"yellow"},{"score":{"name":"#pending","objective":"rims_signup"},"color":"gold"},{"text":" 人。","color":"yellow"}]
execute if score plan_phase rims_plan matches 2..5 if score plan_game rims_plan = #game rims_signup if score #leave_role rims_signup matches 2 run tellraw @a [{"text":"[RIMS] ","color":"gold","bold":true},{"selector":"@s","color":"yellow"},{"text":" 已退出观战位，当前观战位 ","color":"yellow"},{"score":{"name":"#aux_pending","objective":"rims_signup"},"color":"gold"},{"text":" 人。","color":"yellow"}]
scoreboard players operation #game rims_signup = #saved_game rims_signup
