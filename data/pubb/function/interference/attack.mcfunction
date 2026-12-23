advancement revoke @s only pubb:player/ext_attack
execute if items entity @s weapon.mainhand minecraft:iron_sword[minecraft:custom_data~{id:"rims:interfere_pollute"}] run execute as @a[tag=rims_ext_victim,limit=1,distance=..6,sort=nearest] run function pubb:interference/apply/pollute
execute if items entity @s weapon.mainhand minecraft:stone_sword[minecraft:custom_data~{id:"rims:interfere_erode"}] run execute as @a[tag=rims_ext_victim,limit=1,distance=..6,sort=nearest] run function pubb:interference/apply/erode
execute if items entity @s weapon.mainhand minecraft:stone_sword[minecraft:custom_data~{id:"rims:interfere_shuffle"}] run execute as @a[tag=rims_ext_victim,limit=1,distance=..6,sort=nearest] run function pubb:interference/apply/shuffle
execute if items entity @s weapon.mainhand minecraft:breeze_rod[minecraft:custom_data~{id:"rims:interfere_disarm"}] run execute as @a[tag=rims_ext_victim,limit=1,distance=..6,sort=nearest] run function pubb:interference/apply/disarm
execute if items entity @s weapon.mainhand minecraft:golden_sword[minecraft:custom_data~{id:"rims:interfere_corrupt"}] run execute as @a[tag=rims_ext_victim,limit=1,distance=..6,sort=nearest] run function pubb:interference/apply/corrupt
execute if items entity @s weapon.mainhand minecraft:breeze_rod[minecraft:custom_data~{id:"rims:interfere_disarm"}] if entity @a[tag=rims_ext_victim,limit=1,distance=..6] run item replace entity @s weapon.mainhand with minecraft:air
tag @a remove rims_ext_victim
