clear @s
give @s minecraft:blue_wool 64
loot give @s loot bridge:kit/sword
give @s minecraft:bow
give @s minecraft:arrow 3
give @s minecraft:shears
give @s minecraft:snowball 16
give @s minecraft:golden_apple 8
item replace entity @s armor.head with minecraft:leather_helmet
item replace entity @s armor.chest with minecraft:leather_chestplate
item replace entity @s armor.legs with minecraft:leather_leggings
item replace entity @s armor.feet with minecraft:leather_boots
scoreboard players operation @s br_arrow = arrow_regen br_cfg
scoreboard players set @s br_arrows 3
