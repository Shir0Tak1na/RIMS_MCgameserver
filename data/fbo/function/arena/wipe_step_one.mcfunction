# 执行一段 7 层清场切片并把 #wipe_y 推进 7；超出 319 时直接跳过。
execute if score #wipe_y fbo_tmp matches 320.. run return 0
scoreboard players operation #wipe_y1 fbo_tmp = #wipe_y fbo_tmp
scoreboard players add #wipe_y1 fbo_tmp 6
execute if score #wipe_y1 fbo_tmp matches 320.. run scoreboard players set #wipe_y1 fbo_tmp 319
execute store result storage fbo:wipe slice.y0 int 1 run scoreboard players get #wipe_y fbo_tmp
execute store result storage fbo:wipe slice.y1 int 1 run scoreboard players get #wipe_y1 fbo_tmp
function fbo:arena/wipe_slice with storage fbo:wipe slice
scoreboard players add #wipe_y fbo_tmp 7
