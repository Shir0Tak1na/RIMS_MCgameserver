# 以参赛玩家为 @s：在传送前记录主世界位置（×100 精度），并清成统一的 FBO 入场状态。
tag @s remove fbo_out
tag @s remove fbo_winner
scoreboard players add @s fbo_wins 0
execute store result score @s fbo_rx run data get entity @s Pos[0] 100
execute store result score @s fbo_ry run data get entity @s Pos[1] 100
execute store result score @s fbo_rz run data get entity @s Pos[2] 100
gamemode adventure @s
clear @s
effect clear @s
