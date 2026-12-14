execute as @a[tag=cp_alive] store result score @s cp_y run data get entity @s Pos[1]
execute as @a[tag=cp_alive] run execute if score @s cp_y <= #fall_min cp_tmp run function colorparty:player/eliminate
function colorparty:round/count_alive
scoreboard players remove #fall cp_tmp 1
execute if score #fall cp_tmp matches ..0 run function colorparty:round/resolve
