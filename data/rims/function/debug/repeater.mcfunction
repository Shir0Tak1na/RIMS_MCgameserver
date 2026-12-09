# 诊断：/function rims:debug/repeater（手持诸葛连弩）
tellraw @s {"text":"[repeater] 当前手持物品：","color":"gold"}
data get entity @s SelectedItem.id
data get entity @s SelectedItem.components
scoreboard players get @s rims_ammo
