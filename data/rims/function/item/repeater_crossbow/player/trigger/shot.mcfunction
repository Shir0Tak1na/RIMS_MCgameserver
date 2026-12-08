advancement revoke @s only rims:player/shot_repeater_crossbow
execute if items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow",fresh:1}] run function rims:item/repeater_crossbow/init_main
execute if items entity @s weapon.offhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow",fresh:1}] run function rims:item/repeater_crossbow/init_off
execute unless score @s rims_ammo matches 1.. run scoreboard players set @s rims_ammo 32
scoreboard players remove @s rims_ammo 1
execute if score @s rims_ammo matches 1.. run function rims:item/repeater_crossbow/reload
execute if score @s rims_ammo matches 1.. run title @s actionbar {"text":"诸葛连弩 剩余 ","color":"#9fd8ff","extra":[{"score":{"name":"@s","objective":"rims_ammo"}},{"text":" / 32"}]}
execute if score @s rims_ammo matches ..0 run title @s actionbar {"text":"诸葛连弩：弹匣已空。","color":"#ff5a5a"}
