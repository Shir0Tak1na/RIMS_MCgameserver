# 管理/调试：免费装满，不扣箭
execute if items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow"}] run loot replace entity @s weapon.mainhand loot rims:item/repeater_crossbow/loaded
execute if items entity @s weapon.offhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow"}] run loot replace entity @s weapon.offhand loot rims:item/repeater_crossbow/loaded
execute if items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow"}] run scoreboard players set @s rims_ammo 32
execute if items entity @s weapon.offhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow"}] run scoreboard players set @s rims_ammo 32
execute if items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow"}] run title @s actionbar {"text":"诸葛连弩：已重装 32 / 32","color":"#9fd8ff"}
