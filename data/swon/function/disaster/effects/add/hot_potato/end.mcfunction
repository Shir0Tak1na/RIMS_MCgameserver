execute as @a[tag=swon_alive,tag=swon_hot_carrier] at @s run summon minecraft:tnt ~ ~ ~ {fuse:0,Tags:["swon_hot_bomb"]}
clear @a[tag=swon_participant] minecraft:nether_star[minecraft:custom_data~{swon_hot_potato:1b}]
tag @a remove swon_hot_carrier