# 随机目标色；如果该颜色格子太少，改用数量最多的颜色
execute store result score #target cp_tmp run random value 1..16
execute if score #target cp_tmp matches 1 if score #c1 cp_count < min_tiles cp_cfg run scoreboard players operation #target cp_tmp = #best cp_tmp
execute if score #target cp_tmp matches 2 if score #c2 cp_count < min_tiles cp_cfg run scoreboard players operation #target cp_tmp = #best cp_tmp
execute if score #target cp_tmp matches 3 if score #c3 cp_count < min_tiles cp_cfg run scoreboard players operation #target cp_tmp = #best cp_tmp
execute if score #target cp_tmp matches 4 if score #c4 cp_count < min_tiles cp_cfg run scoreboard players operation #target cp_tmp = #best cp_tmp
execute if score #target cp_tmp matches 5 if score #c5 cp_count < min_tiles cp_cfg run scoreboard players operation #target cp_tmp = #best cp_tmp
execute if score #target cp_tmp matches 6 if score #c6 cp_count < min_tiles cp_cfg run scoreboard players operation #target cp_tmp = #best cp_tmp
execute if score #target cp_tmp matches 7 if score #c7 cp_count < min_tiles cp_cfg run scoreboard players operation #target cp_tmp = #best cp_tmp
execute if score #target cp_tmp matches 8 if score #c8 cp_count < min_tiles cp_cfg run scoreboard players operation #target cp_tmp = #best cp_tmp
execute if score #target cp_tmp matches 9 if score #c9 cp_count < min_tiles cp_cfg run scoreboard players operation #target cp_tmp = #best cp_tmp
execute if score #target cp_tmp matches 10 if score #c10 cp_count < min_tiles cp_cfg run scoreboard players operation #target cp_tmp = #best cp_tmp
execute if score #target cp_tmp matches 11 if score #c11 cp_count < min_tiles cp_cfg run scoreboard players operation #target cp_tmp = #best cp_tmp
execute if score #target cp_tmp matches 12 if score #c12 cp_count < min_tiles cp_cfg run scoreboard players operation #target cp_tmp = #best cp_tmp
execute if score #target cp_tmp matches 13 if score #c13 cp_count < min_tiles cp_cfg run scoreboard players operation #target cp_tmp = #best cp_tmp
execute if score #target cp_tmp matches 14 if score #c14 cp_count < min_tiles cp_cfg run scoreboard players operation #target cp_tmp = #best cp_tmp
execute if score #target cp_tmp matches 15 if score #c15 cp_count < min_tiles cp_cfg run scoreboard players operation #target cp_tmp = #best cp_tmp
execute if score #target cp_tmp matches 16 if score #c16 cp_count < min_tiles cp_cfg run scoreboard players operation #target cp_tmp = #best cp_tmp
