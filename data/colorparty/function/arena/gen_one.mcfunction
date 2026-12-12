execute if score #ti cp_tmp matches 400.. run return 0

scoreboard players operation #tx cp_tmp = #ti cp_tmp
scoreboard players operation #tx cp_tmp %= #20 cp_tmp
scoreboard players operation #tz cp_tmp = #ti cp_tmp
scoreboard players operation #tz cp_tmp /= #20 cp_tmp

scoreboard players operation #x cp_tmp = #tx cp_tmp
scoreboard players operation #x cp_tmp *= #3 cp_tmp
scoreboard players operation #x cp_tmp += #base_x cp_tmp
scoreboard players operation #z cp_tmp = #tz cp_tmp
scoreboard players operation #z cp_tmp *= #3 cp_tmp
scoreboard players operation #z cp_tmp += #base_z cp_tmp

scoreboard players operation #x2 cp_tmp = #x cp_tmp
scoreboard players add #x2 cp_tmp 2
scoreboard players operation #z2 cp_tmp = #z cp_tmp
scoreboard players add #z2 cp_tmp 2

execute store result score #c cp_tmp run random value 1..16
execute store result score #m cp_tmp run random value 1..2
execute if score #c cp_tmp matches 1 if score #m cp_tmp matches 1 run data modify storage colorparty:tmp block set value "minecraft:white_concrete"
execute if score #c cp_tmp matches 1 if score #m cp_tmp matches 2 run data modify storage colorparty:tmp block set value "minecraft:white_terracotta"
execute if score #c cp_tmp matches 2 if score #m cp_tmp matches 1 run data modify storage colorparty:tmp block set value "minecraft:light_gray_concrete"
execute if score #c cp_tmp matches 2 if score #m cp_tmp matches 2 run data modify storage colorparty:tmp block set value "minecraft:light_gray_terracotta"
execute if score #c cp_tmp matches 3 if score #m cp_tmp matches 1 run data modify storage colorparty:tmp block set value "minecraft:gray_concrete"
execute if score #c cp_tmp matches 3 if score #m cp_tmp matches 2 run data modify storage colorparty:tmp block set value "minecraft:gray_terracotta"
execute if score #c cp_tmp matches 4 if score #m cp_tmp matches 1 run data modify storage colorparty:tmp block set value "minecraft:black_concrete"
execute if score #c cp_tmp matches 4 if score #m cp_tmp matches 2 run data modify storage colorparty:tmp block set value "minecraft:black_terracotta"
execute if score #c cp_tmp matches 5 if score #m cp_tmp matches 1 run data modify storage colorparty:tmp block set value "minecraft:brown_concrete"
execute if score #c cp_tmp matches 5 if score #m cp_tmp matches 2 run data modify storage colorparty:tmp block set value "minecraft:brown_terracotta"
execute if score #c cp_tmp matches 6 if score #m cp_tmp matches 1 run data modify storage colorparty:tmp block set value "minecraft:red_concrete"
execute if score #c cp_tmp matches 6 if score #m cp_tmp matches 2 run data modify storage colorparty:tmp block set value "minecraft:red_terracotta"
execute if score #c cp_tmp matches 7 if score #m cp_tmp matches 1 run data modify storage colorparty:tmp block set value "minecraft:orange_concrete"
execute if score #c cp_tmp matches 7 if score #m cp_tmp matches 2 run data modify storage colorparty:tmp block set value "minecraft:orange_terracotta"
execute if score #c cp_tmp matches 8 if score #m cp_tmp matches 1 run data modify storage colorparty:tmp block set value "minecraft:yellow_concrete"
execute if score #c cp_tmp matches 8 if score #m cp_tmp matches 2 run data modify storage colorparty:tmp block set value "minecraft:yellow_terracotta"
execute if score #c cp_tmp matches 9 if score #m cp_tmp matches 1 run data modify storage colorparty:tmp block set value "minecraft:lime_concrete"
execute if score #c cp_tmp matches 9 if score #m cp_tmp matches 2 run data modify storage colorparty:tmp block set value "minecraft:lime_terracotta"
execute if score #c cp_tmp matches 10 if score #m cp_tmp matches 1 run data modify storage colorparty:tmp block set value "minecraft:green_concrete"
execute if score #c cp_tmp matches 10 if score #m cp_tmp matches 2 run data modify storage colorparty:tmp block set value "minecraft:green_terracotta"
execute if score #c cp_tmp matches 11 if score #m cp_tmp matches 1 run data modify storage colorparty:tmp block set value "minecraft:cyan_concrete"
execute if score #c cp_tmp matches 11 if score #m cp_tmp matches 2 run data modify storage colorparty:tmp block set value "minecraft:cyan_terracotta"
execute if score #c cp_tmp matches 12 if score #m cp_tmp matches 1 run data modify storage colorparty:tmp block set value "minecraft:light_blue_concrete"
execute if score #c cp_tmp matches 12 if score #m cp_tmp matches 2 run data modify storage colorparty:tmp block set value "minecraft:light_blue_terracotta"
execute if score #c cp_tmp matches 13 if score #m cp_tmp matches 1 run data modify storage colorparty:tmp block set value "minecraft:blue_concrete"
execute if score #c cp_tmp matches 13 if score #m cp_tmp matches 2 run data modify storage colorparty:tmp block set value "minecraft:blue_terracotta"
execute if score #c cp_tmp matches 14 if score #m cp_tmp matches 1 run data modify storage colorparty:tmp block set value "minecraft:purple_concrete"
execute if score #c cp_tmp matches 14 if score #m cp_tmp matches 2 run data modify storage colorparty:tmp block set value "minecraft:purple_terracotta"
execute if score #c cp_tmp matches 15 if score #m cp_tmp matches 1 run data modify storage colorparty:tmp block set value "minecraft:magenta_concrete"
execute if score #c cp_tmp matches 15 if score #m cp_tmp matches 2 run data modify storage colorparty:tmp block set value "minecraft:magenta_terracotta"
execute if score #c cp_tmp matches 16 if score #m cp_tmp matches 1 run data modify storage colorparty:tmp block set value "minecraft:pink_concrete"
execute if score #c cp_tmp matches 16 if score #m cp_tmp matches 2 run data modify storage colorparty:tmp block set value "minecraft:pink_terracotta"

execute store result storage colorparty:tmp x int 1 run scoreboard players get #x cp_tmp
execute store result storage colorparty:tmp y int 1 run scoreboard players get #floor_y cp_tmp
execute store result storage colorparty:tmp z int 1 run scoreboard players get #z cp_tmp
execute store result storage colorparty:tmp x2 int 1 run scoreboard players get #x2 cp_tmp
execute store result storage colorparty:tmp z2 int 1 run scoreboard players get #z2 cp_tmp
function colorparty:arena/place_tile with storage colorparty:tmp

execute if score #c cp_tmp matches 1 run scoreboard players add #c1 cp_count 1
execute if score #c cp_tmp matches 2 run scoreboard players add #c2 cp_count 1
execute if score #c cp_tmp matches 3 run scoreboard players add #c3 cp_count 1
execute if score #c cp_tmp matches 4 run scoreboard players add #c4 cp_count 1
execute if score #c cp_tmp matches 5 run scoreboard players add #c5 cp_count 1
execute if score #c cp_tmp matches 6 run scoreboard players add #c6 cp_count 1
execute if score #c cp_tmp matches 7 run scoreboard players add #c7 cp_count 1
execute if score #c cp_tmp matches 8 run scoreboard players add #c8 cp_count 1
execute if score #c cp_tmp matches 9 run scoreboard players add #c9 cp_count 1
execute if score #c cp_tmp matches 10 run scoreboard players add #c10 cp_count 1
execute if score #c cp_tmp matches 11 run scoreboard players add #c11 cp_count 1
execute if score #c cp_tmp matches 12 run scoreboard players add #c12 cp_count 1
execute if score #c cp_tmp matches 13 run scoreboard players add #c13 cp_count 1
execute if score #c cp_tmp matches 14 run scoreboard players add #c14 cp_count 1
execute if score #c cp_tmp matches 15 run scoreboard players add #c15 cp_count 1
execute if score #c cp_tmp matches 16 run scoreboard players add #c16 cp_count 1
scoreboard players add #ti cp_tmp 1
