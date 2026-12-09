# 取当前快捷栏槽位，写进 storage 供宏使用
execute store result score #slot rims_ammo run data get entity @s SelectedItemSlot
execute store result storage rims:rep slot int 1 run scoreboard players get #slot rims_ammo
