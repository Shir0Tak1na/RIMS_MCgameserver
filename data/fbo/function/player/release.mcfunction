# 以参赛玩家为 @s：恢复入场前记录的主世界坐标、生存模式和背包清理。
execute store result entity @s Pos[0] double 0.01 run scoreboard players get @s fbo_rx
execute store result entity @s Pos[1] double 0.01 run scoreboard players get @s fbo_ry
execute store result entity @s Pos[2] double 0.01 run scoreboard players get @s fbo_rz
# 顺序必须是先 at @s（位置/朝向），再 in overworld（覆盖维度）。反过来会被 at 拉回 FBO 维度。
execute at @s in minecraft:overworld run tp @s ~ ~ ~
gamemode survival @s
clear @s
effect clear @s
tag @s remove fbo_participant
tag @s remove fbo_alive
tag @s remove fbo_out
scoreboard players reset @s fbo_slot
scoreboard players reset @s fbo_py
scoreboard players reset @s fbo_score
scoreboard players reset @s fbo_last_hit
scoreboard players reset @s fbo_hit_time
