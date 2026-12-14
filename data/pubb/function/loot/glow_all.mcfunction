# 准备期只点亮「露天地面」的物资箱：藏进树冠/屋顶/洞穴的点不点亮，避免地底一片白光
execute as @e[type=armor_stand,tag=loot_point,tag=!lscan_ok,tag=!loot_indoor] at @s run summon minecraft:armor_stand ~0.5 ~1.2 ~0.5 {Invisible:1b,Glowing:1b,NoGravity:1b,Invulnerable:1b,Silent:1b,Tags:["lootglow"]}

execute in pubb:arena run team join loot_all @e[tag=lootglow]

execute as @e[type=armor_stand,tag=loot_point,tag=!lscan_ok,tag=!loot_indoor] at @s run particle minecraft:glow ~0.5 ~1.2 ~0.5 0.3 0.5 0.3 0.01 8 normal
