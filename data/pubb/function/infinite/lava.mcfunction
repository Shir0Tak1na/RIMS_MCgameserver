# 无限熔岩桶：用掉后记录类型与手，由 pubb:infinite/tick 在空桶出现时换回
advancement revoke @s only pubb:infinite/lava
scoreboard players set @s inf_bucket 1
execute unless items entity @s weapon.mainhand minecraft:lava_bucket[minecraft:custom_data~{rims_infinite:"lava"}] run scoreboard players set @s inf_bucket 4
