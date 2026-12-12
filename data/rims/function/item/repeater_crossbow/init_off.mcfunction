# 免费装满（副手，不扣箭）
execute if items entity @s weapon.offhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow"}] run loot replace entity @s weapon.offhand loot rims:item/repeater_crossbow/loaded
execute if items entity @s weapon.offhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow"}] run scoreboard players set @s rims_ammo 32
