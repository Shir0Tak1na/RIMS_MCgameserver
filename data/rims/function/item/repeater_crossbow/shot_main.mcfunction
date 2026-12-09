# 主手诸葛连弩开火：弹匣 -1 并就地续装；mag 缺失时（例如玩家手动上膛）按满弹匣 32 处理
scoreboard players set #mag rims_ammo 32
execute if data entity @s SelectedItem.components."minecraft:custom_data".mag store result score #mag rims_ammo run data get entity @s SelectedItem.components."minecraft:custom_data".mag
scoreboard players remove #mag rims_ammo 1
execute store result storage rims:repeater mag int 1 run scoreboard players get #mag rims_ammo
execute if score #mag rims_ammo matches 0.. run data modify entity @s SelectedItem.components."minecraft:custom_data".mag set from storage rims:repeater mag
execute if score #mag rims_ammo matches 1.. run scoreboard players operation @s rims_ammo = #mag rims_ammo
execute if score #mag rims_ammo matches 1.. run title @s actionbar {"text":"诸葛连弩 剩余 ","color":"#9fd8ff","extra":[{"score":{"name":"@s","objective":"rims_ammo"}},{"text":" / 32"}]}
execute if score #mag rims_ammo matches ..0 run data modify entity @s SelectedItem.components."minecraft:custom_data".mag set value 0
execute if score #mag rims_ammo matches ..0 run title @s actionbar {"text":"诸葛连弩：弹匣已空。","color":"#ff5a5a"}
