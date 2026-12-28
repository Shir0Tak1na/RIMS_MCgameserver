advancement revoke @s only pubb:player/shot_panzerfaust
# 一次性 RPG：开火即发射火球并消耗本体
execute if items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:panzerfaust"}] run function pubb:item/panzerfaust/rpg_fire_main
execute if items entity @s weapon.offhand minecraft:crossbow[minecraft:custom_data~{id:"rims:panzerfaust"}] unless items entity @s weapon.mainhand minecraft:crossbow[minecraft:custom_data~{id:"rims:panzerfaust"}] run function pubb:item/panzerfaust/rpg_fire_off
