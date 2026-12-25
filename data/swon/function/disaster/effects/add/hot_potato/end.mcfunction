execute as @a[tag=swon_alive,tag=swon_hot_carrier] at @s run summon minecraft:tnt ~ ~ ~ {fuse:0,Tags:["swon_hot_bomb"]}
clear @a[tag=swon_participant] minecraft:nether_star[minecraft:custom_data~{swon_hot_potato:1b}]
execute as @a[tag=swon_participant] if items entity @s player.crafting.0 minecraft:nether_star[minecraft:custom_data~{swon_hot_potato:1b}] run item replace entity @s player.crafting.0 with minecraft:air
execute as @a[tag=swon_participant] if items entity @s player.crafting.1 minecraft:nether_star[minecraft:custom_data~{swon_hot_potato:1b}] run item replace entity @s player.crafting.1 with minecraft:air
execute as @a[tag=swon_participant] if items entity @s player.crafting.2 minecraft:nether_star[minecraft:custom_data~{swon_hot_potato:1b}] run item replace entity @s player.crafting.2 with minecraft:air
execute as @a[tag=swon_participant] if items entity @s player.crafting.3 minecraft:nether_star[minecraft:custom_data~{swon_hot_potato:1b}] run item replace entity @s player.crafting.3 with minecraft:air
execute in swon:arena as @e[type=minecraft:item,distance=0..] if items entity @s contents minecraft:nether_star[minecraft:custom_data~{swon_hot_potato:1b}] run kill @s
tag @a remove swon_hot_carrier