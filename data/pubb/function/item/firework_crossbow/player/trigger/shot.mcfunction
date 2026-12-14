advancement revoke @s only pubb:player/shot_firework_crossbow
# 一次性 RPG：开火即发射火球并消耗本体
execute if items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:firework_crossbow"}] run function pubb:item/firework_crossbow/rpg_fire_main
execute if items entity @s weapon.offhand minecraft:crossbow[minecraft:custom_data~{id:"rims:firework_crossbow"}] unless items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:firework_crossbow"}] run function pubb:item/firework_crossbow/rpg_fire_off
