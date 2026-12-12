# 手拉上膛后的补弹（主手）：上膛那一发已由原版扣掉 1 支箭，这里按箭种把弹匣补上。
# 选择顺序：普通箭 → 药水箭（统一折算成普通箭）→ 光灵箭（保留发光）。用 #type 记录命中的箭种，
# 只有命中的那一支分支会执行，避免后续分支误判（-1=没箭 0=普通 1=药水 2=光灵）。
scoreboard players set #type rims_ammo -1
scoreboard players set #ar rims_ammo 0
execute store result score #ar rims_ammo run clear @s minecraft:arrow 31
execute if score #ar rims_ammo matches 1.. run scoreboard players set #type rims_ammo 0
execute if score #type rims_ammo matches -1 run scoreboard players set #ar rims_ammo 0
execute if score #type rims_ammo matches -1 store result score #ar rims_ammo run clear @s minecraft:tipped_arrow 31
execute if score #type rims_ammo matches -1 if score #ar rims_ammo matches 1.. run scoreboard players set #type rims_ammo 1
execute if score #type rims_ammo matches -1 run scoreboard players set #ar rims_ammo 0
execute if score #type rims_ammo matches -1 store result score #ar rims_ammo run clear @s minecraft:spectral_arrow 31
execute if score #type rims_ammo matches -1 if score #ar rims_ammo matches 1.. run scoreboard players set #type rims_ammo 2
execute if score #type rims_ammo matches 0 run loot replace entity @s weapon.mainhand loot rims:item/repeater_crossbow/loaded
execute if score #type rims_ammo matches 0 run scoreboard players operation @s rims_ammo = #ar rims_ammo
execute if score #type rims_ammo matches 0 run title @s actionbar {"text":"诸葛连弩：装填 ","color":"#9fd8ff","extra":[{"score":{"name":"@s","objective":"rims_ammo"}},{"text":" / 32（另耗 "},{"score":{"name":"#ar","objective":"rims_ammo"}},{"text":" 支普通箭）"}]}
execute if score #type rims_ammo matches 1 run loot replace entity @s weapon.mainhand loot rims:item/repeater_crossbow/loaded
execute if score #type rims_ammo matches 1 run scoreboard players operation @s rims_ammo = #ar rims_ammo
execute if score #type rims_ammo matches 1 run title @s actionbar {"text":"诸葛连弩：装填 ","color":"#9fd8ff","extra":[{"score":{"name":"@s","objective":"rims_ammo"}},{"text":" / 32（药水箭折算 "},{"score":{"name":"#ar","objective":"rims_ammo"}},{"text":" 支普通箭）"}]}
execute if score #type rims_ammo matches 2 run loot replace entity @s weapon.mainhand loot rims:item/repeater_crossbow/loaded_spectral
execute if score #type rims_ammo matches 2 run scoreboard players operation @s rims_ammo = #ar rims_ammo
execute if score #type rims_ammo matches 2 run title @s actionbar {"text":"诸葛连弩：装填 ","color":"#f1ff52","extra":[{"score":{"name":"@s","objective":"rims_ammo"}},{"text":" / 32（另耗 "},{"score":{"name":"#ar","objective":"rims_ammo"}},{"text":" 支光灵箭）"}]}
execute if score #type rims_ammo matches -1 run scoreboard players set @s rims_ammo 0
execute if score #type rims_ammo matches -1 run loot replace entity @s weapon.mainhand loot rims:item/repeater_crossbow/empty
execute if score #type rims_ammo matches -1 run function rims:item/repeater_crossbow/empty
