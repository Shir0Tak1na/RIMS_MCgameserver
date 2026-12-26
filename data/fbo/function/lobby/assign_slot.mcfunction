# 以 @s 执行：按随机顺序发 1..8 号出场点。
scoreboard players add #slot fbo_tmp 1
scoreboard players operation @s fbo_slot = #slot fbo_tmp
