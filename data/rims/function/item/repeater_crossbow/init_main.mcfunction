# 免费装满（主手，不扣箭）
execute if items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow"}] run loot replace entity @s weapon.mainhand loot rims:item/repeater_crossbow/loaded
execute if items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow"}] run scoreboard players set @s rims_ammo 32
