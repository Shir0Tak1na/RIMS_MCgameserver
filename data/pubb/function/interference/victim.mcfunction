# 受害者回调：直接按攻击者主手配对并作用于自己，避免跨玩家共享 tag 与同 tick 顺序竞争
advancement revoke @s only pubb:player/ext_hurt
tag @s add rims_ext_target
execute on attacker if items entity @s weapon.mainhand minecraft:iron_sword[minecraft:custom_data~{id:"rims:interfere_pollution"}] as @a[tag=rims_ext_target,limit=1] run function pubb:interference/apply/pollution
execute on attacker if items entity @s weapon.mainhand minecraft:stone_sword[minecraft:custom_data~{id:"rims:interfere_erosion"}] as @a[tag=rims_ext_target,limit=1] run function pubb:interference/apply/erosion
execute on attacker if items entity @s weapon.mainhand minecraft:stone_sword[minecraft:custom_data~{id:"rims:interfere_shuffler"}] as @a[tag=rims_ext_target,limit=1] run function pubb:interference/apply/shuffler
execute on attacker if items entity @s weapon.mainhand minecraft:golden_sword[minecraft:custom_data~{id:"rims:interfere_corruption"}] as @a[tag=rims_ext_target,limit=1] run function pubb:interference/apply/corruption
execute on attacker if items entity @s weapon.mainhand minecraft:breeze_rod[minecraft:custom_data~{id:"rims:interfere_disarm"}] as @a[tag=rims_ext_target,limit=1] run function pubb:interference/apply/disarm
execute on attacker if items entity @s weapon.mainhand minecraft:breeze_rod[minecraft:custom_data~{id:"rims:interfere_disarm"}] run item replace entity @s weapon.mainhand with minecraft:air
tag @s remove rims_ext_target
