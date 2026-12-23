execute store result score #periodic_due swon_tmp run function swon:disaster/effects/periodic_damage_gate
execute if score #periodic_due swon_tmp matches 0 run return 0
execute as @a[tag=swon_alive,tag=!swon_drought_immune] at @s unless block ~ ~ ~ minecraft:water unless block ~ ~1 ~ minecraft:water unless block ~ ~ ~ minecraft:lava unless block ~ ~1 ~ minecraft:lava run damage @s 1 minecraft:generic
