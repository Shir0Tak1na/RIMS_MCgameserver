# add/claustro：头顶（脚上方第 2 格）有方块就受伤。原来还要求 ~1 非空气，正常 2 格高的空间永远不会触发
execute store result score #periodic_due swon_tmp run function swon:disaster/effects/periodic_damage_gate
execute if score #periodic_due swon_tmp matches 0 run return 0
execute as @a[tag=swon_alive] at @s unless block ~ ~2 ~ minecraft:air unless block ~ ~2 ~ minecraft:cave_air unless block ~ ~2 ~ minecraft:void_air run damage @s 1 minecraft:generic
