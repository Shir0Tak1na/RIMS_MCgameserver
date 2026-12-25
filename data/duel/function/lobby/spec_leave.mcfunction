# @s 观战玩家主动退出观战回主世界
execute unless entity @s[tag=duel_spec] run return 0
tag @s remove duel_spec
gamemode survival @s
function duel:lobby/return_pos
tellraw @s [{"text":"[Duel] ","color":"gold","bold":true},{"text":"已退出观战并返回主世界。","color":"yellow"}]
