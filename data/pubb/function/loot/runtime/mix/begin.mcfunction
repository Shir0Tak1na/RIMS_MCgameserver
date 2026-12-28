data modify storage pubb:loot_rt effects set value []
execute store result score #mix_k rims_loot_rt run random value 1..4
scoreboard players set #mix_done rims_loot_rt 0
scoreboard players set #mix_avail rims_loot_rt 34
scoreboard players set #mix_c0 rims_loot_rt 0
scoreboard players set #mix_c1 rims_loot_rt 0
scoreboard players set #mix_c2 rims_loot_rt 0
scoreboard players set #mix_c3 rims_loot_rt 0
scoreboard players set #mix_c4 rims_loot_rt 0
scoreboard players set #mix_c5 rims_loot_rt 0
scoreboard players set #mix_c6 rims_loot_rt 0
scoreboard players set #mix_c7 rims_loot_rt 0
scoreboard players set #mix_c8 rims_loot_rt 0
scoreboard players set #mix_c9 rims_loot_rt 0
scoreboard players set #mix_c10 rims_loot_rt 0
scoreboard players set #mix_c11 rims_loot_rt 0
scoreboard players set #mix_c12 rims_loot_rt 0
scoreboard players set #mix_c13 rims_loot_rt 0
scoreboard players set #mix_c14 rims_loot_rt 0
scoreboard players set #mix_c15 rims_loot_rt 0
scoreboard players set #mix_c16 rims_loot_rt 0
scoreboard players set #mix_c17 rims_loot_rt 0
scoreboard players set #mix_c18 rims_loot_rt 0
scoreboard players set #mix_c19 rims_loot_rt 0
scoreboard players set #mix_c20 rims_loot_rt 0
scoreboard players set #mix_c21 rims_loot_rt 0
scoreboard players set #mix_c22 rims_loot_rt 0
scoreboard players set #mix_c23 rims_loot_rt 0
scoreboard players set #mix_c24 rims_loot_rt 0
scoreboard players set #mix_c25 rims_loot_rt 0
scoreboard players set #mix_c26 rims_loot_rt 0
scoreboard players set #mix_c27 rims_loot_rt 0
scoreboard players set #mix_c28 rims_loot_rt 0
scoreboard players set #mix_c29 rims_loot_rt 0
scoreboard players set #mix_c30 rims_loot_rt 0
scoreboard players set #mix_c31 rims_loot_rt 0
scoreboard players set #mix_c32 rims_loot_rt 0
scoreboard players set #mix_c33 rims_loot_rt 0
function pubb:loot/runtime/mix/pick
data modify storage pubb:loot_rt modifier set value {"type":"minecraft:set_components","components":{"minecraft:potion_contents":{"custom_effects":[]}}}
data modify storage pubb:loot_rt modifier.components."minecraft:potion_contents".custom_effects set from storage pubb:loot_rt effects
function pubb:loot/runtime/mix/apply with storage pubb:loot_rt
