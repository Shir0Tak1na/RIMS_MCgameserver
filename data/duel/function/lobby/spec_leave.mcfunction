# @s 观战玩家主动退出观战回主世界
execute unless entity @s[tag=duel_spec] run return 0
tag @s remove duel_spec
function duel:game/restore_gamemode
function duel:lobby/return_pos
scoreboard players reset @s duel_match
scoreboard players reset @s duel_gm
scoreboard players reset @s duel_bolt
scoreboard players reset @s duel_bolt_off
scoreboard players reset @s duel_bolt_sel
tellraw @s [{"text":"[Duel] ","color":"gold","bold":true},{"text":"已退出观战并返回主世界。","color":"yellow"}]
