# Blast: custom shockwave with a provisional 1-power damage equivalent. No TNT block damage.
scoreboard players set #rx_cap_x rx_vec 1300
scoreboard players set #rx_negcap rx_vec -1300
scoreboard players set #rx_cap_y rx_vec 450
scoreboard players set #rx_mult rx_vec 1
execute store result score #rx_src_x rx_vec run data get entity @s Pos[0] 1000
execute store result score #rx_src_y rx_vec run data get entity @s Pos[1] 1000
execute store result score #rx_src_z rx_vec run data get entity @s Pos[2] 1000
playsound minecraft:entity.generic.explode master @a ~ ~ ~ 2 1
execute as @a[distance=..5,tag=alive,gamemode=survival] run effect give @s minecraft:slowness 14 9 true
execute as @a[distance=..5,tag=alive,gamemode=survival] run effect give @s minecraft:blindness 14 0 true
execute as @a[distance=..5,tag=alive,gamemode=survival] run effect give @s minecraft:darkness 14 0 true
execute as @a[distance=..5,tag=alive,gamemode=survival] run damage @s 6.0 minecraft:explosion
execute as @e[type=!minecraft:player,distance=..5] if data entity @s Health run damage @s 6.0 minecraft:explosion
execute as @a[distance=..5,tag=alive,gamemode=survival] run function pubb:projectile/impulse_target
execute as @e[type=!minecraft:player,distance=..5] if data entity @s Health run function pubb:projectile/impulse_target
