# 清掉本局刷出来的物资箱：只删点位上的桶，不会误删玩家放的方块
execute as @e[type=armor_stand,tag=loot_point] at @s if block ~ ~ ~ #minecraft:shulker_boxes run setblock ~ ~ ~ air
execute as @e[type=armor_stand,tag=loot_point] at @s if block ~ ~ ~ minecraft:barrel run setblock ~ ~ ~ air
kill @e[type=armor_stand,tag=loot_point]
kill @e[tag=lootglow]
kill @e[tag=cp_glow]
