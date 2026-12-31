execute if score #ti cp_tmp >= #n_chunks cp_tmp run return 0

# 第 #ti 个色块 → 块坐标 (cx, cz)
scoreboard players operation #cx cp_tmp = #ti cp_tmp
scoreboard players operation #cx cp_tmp %= #n cp_tmp
scoreboard players operation #cz cp_tmp = #ti cp_tmp
scoreboard players operation #cz cp_tmp /= #n cp_tmp

# 块起点 = base + c * S * 3
scoreboard players operation #x cp_tmp = #cx cp_tmp
scoreboard players operation #x cp_tmp *= #S cp_tmp
scoreboard players operation #x cp_tmp *= #3 cp_tmp
scoreboard players operation #x cp_tmp += #base_x cp_tmp
scoreboard players operation #z cp_tmp = #cz cp_tmp
scoreboard players operation #z cp_tmp *= #S cp_tmp
scoreboard players operation #z cp_tmp *= #3 cp_tmp
scoreboard players operation #z cp_tmp += #base_z cp_tmp

# 块宽（边缘的块可能不满）：w = min(S, 20 - c*S)
scoreboard players operation #wx cp_tmp = #cx cp_tmp
scoreboard players operation #wx cp_tmp *= #S cp_tmp
scoreboard players operation #wx cp_tmp *= #neg1 cp_tmp
scoreboard players operation #wx cp_tmp += #20 cp_tmp
execute if score #wx cp_tmp > #S cp_tmp run scoreboard players operation #wx cp_tmp = #S cp_tmp
scoreboard players operation #wz cp_tmp = #cz cp_tmp
scoreboard players operation #wz cp_tmp *= #S cp_tmp
scoreboard players operation #wz cp_tmp *= #neg1 cp_tmp
scoreboard players operation #wz cp_tmp += #20 cp_tmp
execute if score #wz cp_tmp > #S cp_tmp run scoreboard players operation #wz cp_tmp = #S cp_tmp

# 实际块面积 = wx*wz：20 不能被 S 整除时边缘块更小，不能按 S*S 计色块面积
scoreboard players operation #area cp_tmp = #wx cp_tmp
scoreboard players operation #area cp_tmp *= #wz cp_tmp

# 终点 = 起点 + w*3 - 1
scoreboard players operation #x2 cp_tmp = #wx cp_tmp
scoreboard players operation #x2 cp_tmp *= #3 cp_tmp
scoreboard players remove #x2 cp_tmp 1
scoreboard players operation #x2 cp_tmp += #x cp_tmp
scoreboard players operation #z2 cp_tmp = #wz cp_tmp
scoreboard players operation #z2 cp_tmp *= #3 cp_tmp
scoreboard players remove #z2 cp_tmp 1
scoreboard players operation #z2 cp_tmp += #z cp_tmp

# 一个色块一个颜色：1..16 混凝土，17..32 陶瓦（两者是不同的格子，不是同一个颜色的两种皮肤）
execute store result score #c cp_tmp run random value 1..32
execute if score #c cp_tmp matches 1 run data modify storage colorparty:tmp block set value "minecraft:white_concrete"
execute if score #c cp_tmp matches 2 run data modify storage colorparty:tmp block set value "minecraft:light_gray_concrete"
execute if score #c cp_tmp matches 3 run data modify storage colorparty:tmp block set value "minecraft:gray_concrete"
execute if score #c cp_tmp matches 4 run data modify storage colorparty:tmp block set value "minecraft:black_concrete"
execute if score #c cp_tmp matches 5 run data modify storage colorparty:tmp block set value "minecraft:brown_concrete"
execute if score #c cp_tmp matches 6 run data modify storage colorparty:tmp block set value "minecraft:red_concrete"
execute if score #c cp_tmp matches 7 run data modify storage colorparty:tmp block set value "minecraft:orange_concrete"
execute if score #c cp_tmp matches 8 run data modify storage colorparty:tmp block set value "minecraft:yellow_concrete"
execute if score #c cp_tmp matches 9 run data modify storage colorparty:tmp block set value "minecraft:lime_concrete"
execute if score #c cp_tmp matches 10 run data modify storage colorparty:tmp block set value "minecraft:green_concrete"
execute if score #c cp_tmp matches 11 run data modify storage colorparty:tmp block set value "minecraft:cyan_concrete"
execute if score #c cp_tmp matches 12 run data modify storage colorparty:tmp block set value "minecraft:light_blue_concrete"
execute if score #c cp_tmp matches 13 run data modify storage colorparty:tmp block set value "minecraft:blue_concrete"
execute if score #c cp_tmp matches 14 run data modify storage colorparty:tmp block set value "minecraft:purple_concrete"
execute if score #c cp_tmp matches 15 run data modify storage colorparty:tmp block set value "minecraft:magenta_concrete"
execute if score #c cp_tmp matches 16 run data modify storage colorparty:tmp block set value "minecraft:pink_concrete"
execute if score #c cp_tmp matches 17 run data modify storage colorparty:tmp block set value "minecraft:white_terracotta"
execute if score #c cp_tmp matches 18 run data modify storage colorparty:tmp block set value "minecraft:light_gray_terracotta"
execute if score #c cp_tmp matches 19 run data modify storage colorparty:tmp block set value "minecraft:gray_terracotta"
execute if score #c cp_tmp matches 20 run data modify storage colorparty:tmp block set value "minecraft:black_terracotta"
execute if score #c cp_tmp matches 21 run data modify storage colorparty:tmp block set value "minecraft:brown_terracotta"
execute if score #c cp_tmp matches 22 run data modify storage colorparty:tmp block set value "minecraft:red_terracotta"
execute if score #c cp_tmp matches 23 run data modify storage colorparty:tmp block set value "minecraft:orange_terracotta"
execute if score #c cp_tmp matches 24 run data modify storage colorparty:tmp block set value "minecraft:yellow_terracotta"
execute if score #c cp_tmp matches 25 run data modify storage colorparty:tmp block set value "minecraft:lime_terracotta"
execute if score #c cp_tmp matches 26 run data modify storage colorparty:tmp block set value "minecraft:green_terracotta"
execute if score #c cp_tmp matches 27 run data modify storage colorparty:tmp block set value "minecraft:cyan_terracotta"
execute if score #c cp_tmp matches 28 run data modify storage colorparty:tmp block set value "minecraft:light_blue_terracotta"
execute if score #c cp_tmp matches 29 run data modify storage colorparty:tmp block set value "minecraft:blue_terracotta"
execute if score #c cp_tmp matches 30 run data modify storage colorparty:tmp block set value "minecraft:purple_terracotta"
execute if score #c cp_tmp matches 31 run data modify storage colorparty:tmp block set value "minecraft:magenta_terracotta"
execute if score #c cp_tmp matches 32 run data modify storage colorparty:tmp block set value "minecraft:pink_terracotta"

execute store result storage colorparty:tmp x int 1 run scoreboard players get #x cp_tmp
execute store result storage colorparty:tmp y int 1 run scoreboard players get #floor_y cp_tmp
execute store result storage colorparty:tmp z int 1 run scoreboard players get #z cp_tmp
execute store result storage colorparty:tmp x2 int 1 run scoreboard players get #x2 cp_tmp
execute store result storage colorparty:tmp z2 int 1 run scoreboard players get #z2 cp_tmp
function colorparty:arena/place_tile with storage colorparty:tmp

execute if score #c cp_tmp matches 1 run scoreboard players operation #c1 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 2 run scoreboard players operation #c2 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 3 run scoreboard players operation #c3 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 4 run scoreboard players operation #c4 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 5 run scoreboard players operation #c5 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 6 run scoreboard players operation #c6 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 7 run scoreboard players operation #c7 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 8 run scoreboard players operation #c8 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 9 run scoreboard players operation #c9 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 10 run scoreboard players operation #c10 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 11 run scoreboard players operation #c11 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 12 run scoreboard players operation #c12 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 13 run scoreboard players operation #c13 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 14 run scoreboard players operation #c14 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 15 run scoreboard players operation #c15 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 16 run scoreboard players operation #c16 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 17 run scoreboard players operation #c17 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 18 run scoreboard players operation #c18 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 19 run scoreboard players operation #c19 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 20 run scoreboard players operation #c20 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 21 run scoreboard players operation #c21 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 22 run scoreboard players operation #c22 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 23 run scoreboard players operation #c23 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 24 run scoreboard players operation #c24 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 25 run scoreboard players operation #c25 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 26 run scoreboard players operation #c26 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 27 run scoreboard players operation #c27 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 28 run scoreboard players operation #c28 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 29 run scoreboard players operation #c29 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 30 run scoreboard players operation #c30 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 31 run scoreboard players operation #c31 cp_count += #area cp_tmp
execute if score #c cp_tmp matches 32 run scoreboard players operation #c32 cp_count += #area cp_tmp
scoreboard players add #ti cp_tmp 1
