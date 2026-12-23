# add/suspension_bridge 效果模块
execute store result score #periodic_due swon_tmp run function swon:disaster/effects/periodic_damage_gate
execute if score #periodic_due swon_tmp matches 0 run return 0
execute as @a[tag=swon_alive] at @s unless entity @a[tag=swon_alive,distance=0.01..14] run damage @s 1 minecraft:generic
