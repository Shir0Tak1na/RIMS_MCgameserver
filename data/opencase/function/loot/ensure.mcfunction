# 落地 10 秒后补漏：点位处没有容器就补一个
execute as @e[type=armor_stand,tag=loot_point] at @s unless block ~ ~ ~ #minecraft:shulker_boxes unless block ~ ~ ~ minecraft:barrel run function opencase:loot/fallback
