execute unless data entity @s {OnGround:1b} run return 0
tag @s add rims_ext_observed
execute if data entity @s Item.components."minecraft:custom_data"{id:"rims:trap_mine"} at @s run function pubb:trap/deploy/mine
execute if data entity @s Item.components."minecraft:custom_data"{id:"rims:trap_pit"} at @s run function pubb:trap/deploy/pit
execute if data entity @s Item.components."minecraft:custom_data"{id:"rims:trap_status"} at @s run function pubb:trap/deploy/status
execute if data entity @s Item.components."minecraft:custom_data"{id:"rims:trap_reveal"} at @s run function pubb:trap/deploy/reveal
