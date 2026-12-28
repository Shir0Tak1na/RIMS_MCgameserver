advancement revoke @s only pubb:player/ext_attack
execute if items entity @s weapon.mainhand minecraft:iron_sword[minecraft:custom_data~{id:"rims:interfere_pollution"}] run execute as @a[tag=rims_ext_victim,limit=1,distance=..6,sort=nearest] run function pubb:interference/apply/pollution
execute if items entity @s weapon.mainhand minecraft:stone_sword[minecraft:custom_data~{id:"rims:interfere_erosion"}] run execute as @a[tag=rims_ext_victim,limit=1,distance=..6,sort=nearest] run function pubb:interference/apply/erosion
execute if items entity @s weapon.mainhand minecraft:stone_sword[minecraft:custom_data~{id:"rims:interfere_shuffler"}] run execute as @a[tag=rims_ext_victim,limit=1,distance=..6,sort=nearest] run function pubb:interference/apply/shuffler
execute if items entity @s weapon.mainhand minecraft:breeze_rod[minecraft:custom_data~{id:"rims:interfere_disarm"}] run execute as @a[tag=rims_ext_victim,limit=1,distance=..6,sort=nearest] run function pubb:interference/apply/disarm
execute if items entity @s weapon.mainhand minecraft:golden_sword[minecraft:custom_data~{id:"rims:interfere_corruption"}] run execute as @a[tag=rims_ext_victim,limit=1,distance=..6,sort=nearest] run function pubb:interference/apply/corruption
execute if items entity @s weapon.mainhand minecraft:breeze_rod[minecraft:custom_data~{id:"rims:interfere_disarm"}] if entity @a[tag=rims_ext_victim,limit=1,distance=..6] run item replace entity @s weapon.mainhand with minecraft:air
tag @a remove rims_ext_victim
