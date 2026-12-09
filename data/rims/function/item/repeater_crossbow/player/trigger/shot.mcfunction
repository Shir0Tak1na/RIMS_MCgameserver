advancement revoke @s only rims:player/shot_repeater_crossbow
execute if items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow"}] run function rims:item/repeater_crossbow/shot_main
execute if items entity @s weapon.offhand minecraft:crossbow[minecraft:custom_data~{id:"rims:repeater_crossbow"}] run function rims:item/repeater_crossbow/shot_off
