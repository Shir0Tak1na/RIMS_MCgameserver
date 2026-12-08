# 无限水桶：用掉后记录类型与手，由 rims:infinite/tick 在空桶出现时换回
advancement revoke @s only rims:infinite/water
scoreboard players set @s inf_last 2
execute unless items entity @s weapon.mainhand minecraft:water_bucket[minecraft:custom_data~{rims_infinite:"water"}] run scoreboard players set @s inf_last 5
