# 攻击者：近战命中后检查主手是否为菇；目标由受害者留下的 rims_mush_pending 标记配对
advancement revoke @s only pubb:player/mushroom_attack
execute in pubb:arena run execute if items entity @s weapon.mainhand minecraft:red_mushroom[minecraft:custom_data~{rims_mushroom:"shrink"}] if entity @a[tag=rims_mush_pending,limit=1,distance=..6] run function pubb:mushroom/hit_shrink
execute in pubb:arena run execute if items entity @s weapon.mainhand minecraft:brown_mushroom[minecraft:custom_data~{rims_mushroom:"grow"}] if entity @a[tag=rims_mush_pending,limit=1,distance=..6] run function pubb:mushroom/hit_grow
tag @a remove rims_mush_pending
