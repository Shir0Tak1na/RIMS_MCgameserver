# 装填（主手）：从背包取最多 32 支箭装进弹匣，1 支箭 = 1 发（创造模式同样要扣箭）
scoreboard players set #ar rims_ammo 0
execute store result score #ar rims_ammo run clear @s minecraft:arrow 32
execute if score #ar rims_ammo matches 1.. run loot replace entity @s weapon.mainhand loot rims:item/repeater_crossbow/loaded
execute if score #ar rims_ammo matches 1.. run scoreboard players operation @s rims_ammo = #ar rims_ammo
execute if score #ar rims_ammo matches 1.. run title @s actionbar {"text":"诸葛连弩：装填 ","color":"#9fd8ff","extra":[{"score":{"name":"@s","objective":"rims_ammo"}},{"text":" / 32（消耗 "},{"score":{"name":"#ar","objective":"rims_ammo"}},{"text":" 支箭）"}]}
