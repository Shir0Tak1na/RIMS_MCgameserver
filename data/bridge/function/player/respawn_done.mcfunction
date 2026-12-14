gamemode survival @s
execute if entity @s[tag=br_red] run execute in bridge:arena run tp @s 0.5 86 -27.5 0 0
execute if entity @s[tag=br_blue] run execute in bridge:arena run tp @s 0.5 86 28.5 180 0
tag @s remove br_respawning
tag @s add br_alive
# 复活时补满血量 / 饱食度，并重贴全程抗性（refresh 内部会调 player/match_buffs）
function bridge:player/refresh
function bridge:kit/give
# 出生保护只剩 3 秒抗火：全程已经是抗性 I，再叠一层 Resistance II 会把 I 顶掉，
# 3 秒到期后效果整条消失，反而变成「复活后没有任何抗性」
effect give @s minecraft:fire_resistance 3 0 true
title @s actionbar {"text":"RESPAWN","color":"green","bold":true,"extra":[{"text":" · ","color":"dark_gray"},{"text":"3 秒抗火","color":"gray"}]}
