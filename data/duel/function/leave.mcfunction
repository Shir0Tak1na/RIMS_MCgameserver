# Duel 统一报名退出入口（/function duel:leave）：
#   对局中已入场的观战者 → 退出观战回主世界；报名候场的正常单挑位/观战位 → 按统一报名身份退出（不影响其他玩法报名）。
function duel:load
execute unless entity @s[type=minecraft:player] run return 0
execute if entity @s[tag=duel_spec] run function duel:lobby/spec_leave
execute if entity @s[tag=duel_spec] run return 0
function duel:signup/limits
execute unless entity @s[tag=rims_signup_pending] run tellraw @s [{"text":"[Duel] ","color":"gold","bold":true},{"text":"你没有 Duel 报名或观战记录。","color":"gray"}]
execute unless entity @s[tag=rims_signup_pending] run return 0
execute unless score @s rims_signup_game matches 7 run tellraw @s [{"text":"[Duel] ","color":"gold","bold":true},{"text":"你没有 Duel 报名或观战记录。","color":"gray"}]
execute unless score @s rims_signup_game matches 7 run return 0
function rims:signup/leave_game
