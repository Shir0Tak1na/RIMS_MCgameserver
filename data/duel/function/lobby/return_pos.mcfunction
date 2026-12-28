# 将 @s 送回入场前记录的主世界坐标（宏安全回传）
execute store result storage duel:tp pos.x int 1 run scoreboard players get @s duel_rx
execute store result storage duel:tp pos.y int 1 run scoreboard players get @s duel_ry
execute store result storage duel:tp pos.z int 1 run scoreboard players get @s duel_rz
function duel:lobby/tp_overworld with storage duel:tp pos
