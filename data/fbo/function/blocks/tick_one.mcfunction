# @s 是一个羊毛追踪标记，执行位置就是它记录的羊毛方块坐标。
# 玩家提前用剪刀拆掉羊毛后，标记在下一次检查时自行删除，不会误删后来放在同一格的其他方块。
execute unless block ~ ~ ~ minecraft:white_wool run kill @s
execute unless block ~ ~ ~ minecraft:white_wool run return 0
scoreboard players remove @s fbo_wool_age 1
execute if score @s fbo_wool_age matches ..0 run function fbo:blocks/expire
