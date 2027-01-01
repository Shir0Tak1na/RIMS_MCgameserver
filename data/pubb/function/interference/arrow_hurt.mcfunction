# 箭伤回调：只认射箭者主手，直接作用到本次受伤者，不使用全局共享 tag
advancement revoke @s only pubb:player/ext_arrow_hurt
tag @s add rims_ext_target
execute on attacker if items entity @s weapon.mainhand minecraft:bow[minecraft:custom_data~{id:"rims:interfere_qilin"}] as @a[tag=rims_ext_target,limit=1] run function pubb:interference/apply/qilin
tag @s remove rims_ext_target
