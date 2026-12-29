# 报名 Duel 的正常单挑位（统一报名主报名位 role=1）：选择模式即自动报名，满 2 人自动开打。
function duel:load
execute unless entity @s[type=minecraft:player] run return 0
execute unless dimension minecraft:overworld run tellraw @s {"text":"[Duel] 请在主世界报名/选择模式。","color":"red"}
execute unless dimension minecraft:overworld run return 0
execute if score #state duel_state matches 2..4 run tellraw @s {"text":"[Duel] 对局进行中，等本局结束后再报名。","color":"red"}
execute if score #state duel_state matches 2..4 run return 0
function duel:signup/limits
function rims:signup/join_player
execute if entity @s[tag=rims_signup_pending] if score @s rims_signup_game matches 7 if score @s rims_signup_role matches 1 run tellraw @s {"text":"[Duel] 已选择正常单挑位：满 2 人自动开打。","color":"gray"}
