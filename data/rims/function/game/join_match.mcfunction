# 对局中途加入的一名参赛者（生存 / 冒险）：补登记 + 提示
# 创造 / 旁观是观众：game/flow 的选择器不会把他们送进来，也不计入 #match_players
scoreboard players add #match_players rims_game 1
tellraw @s {"text":"[Game] 已把你这局补登记为参赛者。","color":"aqua"}
tag @s add alive
