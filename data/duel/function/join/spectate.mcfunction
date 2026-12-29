# 报名 Duel 的观战位（统一报名辅助报名位 role=2）：选择模式即自动报名，不占正常单挑位名额、不设人数上限；
# 开赛时由 duel:game/start 以旁观模式与选手一同传送到 duel:arena 当前地图观战点。
function duel:load
execute unless entity @s[type=minecraft:player] run return 0
execute unless dimension minecraft:overworld run tellraw @s {"text":"[Duel] 请在主世界报名/选择模式。","color":"red"}
execute unless dimension minecraft:overworld run return 0
execute if score #state duel_state matches 2..4 run tellraw @s {"text":"[Duel] 对局进行中，等本局结束后再报名。","color":"red"}
execute if score #state duel_state matches 2..4 run return 0
function duel:signup/limits
function rims:signup/join_aux
execute if entity @s[tag=rims_signup_pending] if score @s rims_signup_game matches 7 if score @s rims_signup_role matches 2 run tellraw @s {"text":"[Duel] 已选择观战位：开赛时以旁观模式进入 Duel 维度观战。","color":"gray"}
