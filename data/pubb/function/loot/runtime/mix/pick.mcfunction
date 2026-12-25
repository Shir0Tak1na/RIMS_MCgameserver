execute if score #mix_done rims_loot_rt >= #mix_k rims_loot_rt run return 0
execute if score #mix_avail rims_loot_rt matches ..0 run return 0
execute store result score #mix_r rims_loot_rt run random value 0..33
execute if score #mix_r rims_loot_rt matches 0 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c0 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 1 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c1 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 2 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c2 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 3 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c3 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 4 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c4 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 5 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c5 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 6 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c6 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 7 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c7 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 8 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c8 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 9 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c9 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 10 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c10 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 11 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c11 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 12 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c12 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 13 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c13 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 14 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c14 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 15 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c15 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 16 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c16 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 17 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c17 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 18 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c18 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 19 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c19 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 20 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c20 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 21 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c21 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 22 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c22 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 23 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c23 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 24 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c24 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 25 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c25 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 26 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c26 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 27 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c27 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 28 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c28 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 29 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c29 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 30 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c30 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 31 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c31 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 32 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c32 rims_loot_rt
execute if score #mix_r rims_loot_rt matches 33 run scoreboard players operation #mix_chosen rims_loot_rt = #mix_c33 rims_loot_rt
execute if score #mix_chosen rims_loot_rt matches 1 run return run function pubb:loot/runtime/mix/pick
function pubb:loot/runtime/mix/select
