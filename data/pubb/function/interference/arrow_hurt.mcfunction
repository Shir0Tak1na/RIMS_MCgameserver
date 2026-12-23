advancement revoke @s only pubb:player/ext_arrow_hurt
tag @s add rims_ext_victim
execute on attacker if items entity @s weapon.mainhand minecraft:bow[minecraft:custom_data~{id:"rims:interfere_qilin"}] as @a[tag=rims_ext_victim,limit=1] run function pubb:interference/apply/qilin
tag @a remove rims_ext_victim
