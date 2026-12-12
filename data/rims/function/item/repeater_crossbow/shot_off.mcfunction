# 副手开火：同上
execute unless score @s rims_ammo matches -2147483648..2147483647 run scoreboard players set @s rims_ammo 32
scoreboard players operation #before rims_ammo = @s rims_ammo
scoreboard players remove @s rims_ammo 1
execute if score @s rims_ammo matches 1.. run loot replace entity @s weapon.offhand loot rims:item/repeater_crossbow/loaded
execute if score @s rims_ammo matches 1.. run title @s actionbar {"text":"诸葛连弩 剩余 ","color":"#9fd8ff","extra":[{"score":{"name":"@s","objective":"rims_ammo"}},{"text":" / 32"}]}
execute if score #before rims_ammo matches ..0 run function rims:item/repeater_crossbow/cock_refill_off
execute if score #before rims_ammo matches 1.. if score @s rims_ammo matches ..0 run loot replace entity @s weapon.offhand loot rims:item/repeater_crossbow/empty
execute if score #before rims_ammo matches 1.. if score @s rims_ammo matches ..0 run function rims:item/repeater_crossbow/empty
