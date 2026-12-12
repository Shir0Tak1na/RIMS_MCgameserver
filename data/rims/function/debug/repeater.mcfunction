# 诊断：/function rims:debug/repeater（手持诸葛连弩）
tellraw @s {"text":"[repeater] 1) 手持物品 id / custom_data / 装填物：","color":"gold"}
data get entity @s SelectedItem.id
data get entity @s SelectedItem.components."minecraft:custom_data"
data get entity @s SelectedItem.components."minecraft:charged_projectiles"
tellraw @s {"text":"[repeater] 2) 弹匣计分板：","color":"gold"}
scoreboard players get @s rims_ammo
tellraw @s {"text":"[repeater] 3) 状态判定：","color":"gold"}
execute if items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow",mag_state:0}] run tellraw @s {"text":"   mag_state=0（空弩态）","color":"gray"}
execute if items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow",mag_state:1}] run tellraw @s {"text":"   mag_state=1（满弹匣态）","color":"gray"}
tellraw @s {"text":"[repeater] 4) 强制 loot replace 后再读（验证替换是否生效）：","color":"gold"}
execute if items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow"}] run loot replace entity @s weapon.mainhand loot rims:item/repeater_crossbow/loaded
data get entity @s SelectedItem.components."minecraft:custom_data"
data get entity @s SelectedItem.components."minecraft:charged_projectiles"
