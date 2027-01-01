# EMT: non-damaging custom shockwave. Drop before moving the targets, so the chests stay at their original feet.
scoreboard players set #rx_cap_x rx_vec 1400
scoreboard players set #rx_negcap rx_vec -1400
scoreboard players set #rx_cap_y rx_vec 450
scoreboard players set #rx_mult rx_vec 1
execute store result score #rx_src_x rx_vec run data get entity @s Pos[0] 1000
execute store result score #rx_src_y rx_vec run data get entity @s Pos[1] 1000
execute store result score #rx_src_z rx_vec run data get entity @s Pos[2] 1000
playsound minecraft:entity.generic.explode master @a ~ ~ ~ 2 1
title @a[distance=..12,gamemode=!spectator] actionbar {"text":"电磁冲击 · 范围内目标已被缴械","color":"aqua"}
execute as @a[distance=..7,tag=alive,gamemode=survival] at @s run function pubb:inventory/drop_all
execute as @e[type=!minecraft:player,distance=..7] at @s if data entity @s Health run function pubb:inventory/drop_mob_equip
execute as @a[distance=..7,tag=alive,gamemode=survival] run function pubb:projectile/impulse_target
execute as @e[type=!minecraft:player,distance=..7] if data entity @s Health run function pubb:projectile/impulse_target
