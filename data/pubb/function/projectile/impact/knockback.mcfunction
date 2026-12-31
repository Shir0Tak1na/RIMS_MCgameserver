# Impact: damaging low-power blast; players and mobs are pushed by native wind-blast impulses.
scoreboard players set #rx_cap_x rx_vec 3000
scoreboard players set #rx_negcap rx_vec -3000
scoreboard players set #rx_cap_y rx_vec 900
scoreboard players set #rx_mult rx_vec 5
execute store result score #rx_src_x rx_vec run data get entity @s Pos[0] 1000
execute store result score #rx_src_y rx_vec run data get entity @s Pos[1] 1000
execute store result score #rx_src_z rx_vec run data get entity @s Pos[2] 1000
playsound minecraft:entity.generic.explode master @a ~ ~ ~ 2 1
execute as @a[distance=..6,tag=alive,gamemode=survival] run damage @s 12.0 minecraft:explosion
execute as @e[type=!minecraft:player,distance=..6] if data entity @s Health run damage @s 12.0 minecraft:explosion
execute as @a[distance=..8,tag=alive,gamemode=survival] at @s anchored eyes run function pubb:projectile/impact/knockback_wind_target
execute as @e[type=!minecraft:player,distance=..8] if data entity @s Health at @s anchored eyes run function pubb:projectile/impact/knockback_wind_target
