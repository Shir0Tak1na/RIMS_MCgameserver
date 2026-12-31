# 受害者回调：直接按攻击者主手配对并落到本次受伤者，避免全局共享 tag 选错目标
advancement revoke @s only pubb:player/mushroom_hurt_player
tag @s add rims_mush_target
execute on attacker if items entity @s weapon.mainhand minecraft:red_mushroom[minecraft:custom_data~{rims_mushroom:"shrink"}] run function pubb:mushroom/hit_shrink
execute on attacker if items entity @s weapon.mainhand minecraft:brown_mushroom[minecraft:custom_data~{rims_mushroom:"grow"}] run function pubb:mushroom/hit_grow
tag @s remove rims_mush_target
