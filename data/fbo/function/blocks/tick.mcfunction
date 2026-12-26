# 对局中每 tick 在 fbo:arena 调用：逐个检查还未到期的临时羊毛。
execute as @e[type=minecraft:marker,tag=fbo_wool_tracked] at @s run function fbo:blocks/tick_one
