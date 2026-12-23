# 无限水桶：用掉后记录类型与手，由 pubb:infinite/tick 在空桶出现时换回
advancement revoke @s only pubb:infinite/water
scoreboard players set @s inf_bucket 2
execute unless items entity @s weapon.mainhand minecraft:water_bucket[minecraft:custom_data~{rims_infinite:"water"}] run scoreboard players set @s inf_bucket 5
