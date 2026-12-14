# 清掉本局刷出来的物资箱：只删点位上的桶，不会误删玩家放的方块
execute as @e[type=armor_stand,tag=loot_point] at @s if block ~ ~ ~ #minecraft:shulker_boxes run setblock ~ ~ ~ air
execute as @e[type=armor_stand,tag=loot_point] at @s if block ~ ~ ~ minecraft:barrel run setblock ~ ~ ~ air
execute in pubb:arena run kill @e[type=armor_stand,tag=loot_point]
execute in pubb:arena run kill @e[type=armor_stand,tag=loot_new]
execute in pubb:arena run kill @e[tag=lootglow]
execute in pubb:arena run kill @e[tag=cp_glow]
# 取消还在排队的放点/复核链：否则清场之后它们会继续往场里放箱子，而点位实体已删，下一局再也清不到
schedule clear pubb:loot/summon_point
schedule clear pubb:loot/scan_tick
schedule clear pubb:loot/place_all
schedule clear pubb:loot/ensure
schedule clear pubb:loot/settle
scoreboard players set #glow_on rims_game 0
