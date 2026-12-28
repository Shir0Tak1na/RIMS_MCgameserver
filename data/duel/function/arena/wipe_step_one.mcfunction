# 执行一段 3 层清场切片并推进 #wipe_y += 3（覆盖 y=48..128）
execute if score #wipe_y duel_tmp matches 129.. run return 0
scoreboard players operation #wipe_y1 duel_tmp = #wipe_y duel_tmp
scoreboard players add #wipe_y1 duel_tmp 2
execute if score #wipe_y1 duel_tmp matches 129.. run scoreboard players set #wipe_y1 duel_tmp 128
execute store result storage duel:wipe slice.y0 int 1 run scoreboard players get #wipe_y duel_tmp
execute store result storage duel:wipe slice.y1 int 1 run scoreboard players get #wipe_y1 duel_tmp
function duel:arena/wipe_slice with storage duel:wipe slice
scoreboard players add #wipe_y duel_tmp 3
