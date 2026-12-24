# 兜底：这个点位没有容器时，同样先按配置抽起始档；盒色/名称只标起始档。
# 每次抽取在 draw 表内独立判升档；不要对整箱调用升档命令。
# 落位格必须还能被箱子占掉（空气/水/花草等）；实心块就放弃，别挖墙。
execute unless block ~ ~ ~ #minecraft:replaceable run return 0
execute if block ~ ~ ~ minecraft:lava run return 0
tag @s remove lt_poor
tag @s remove lt_medium
tag @s remove lt_rich
execute store result score loot_r safe_zone run random value 1..100
execute if score loot_r safe_zone <= cfg_tier1 rims_cfg run tag @s add lt_poor
execute if score loot_r safe_zone > cfg_tier1 rims_cfg if score loot_r safe_zone <= cfg_tier2 rims_cfg run tag @s add lt_medium
execute if score loot_r safe_zone > cfg_tier2 rims_cfg run tag @s add lt_rich

execute in pubb:arena run execute if entity @s[tag=lt_poor] run setblock ~ ~ ~ minecraft:light_blue_shulker_box
execute in pubb:arena run execute if entity @s[tag=lt_medium] run setblock ~ ~ ~ minecraft:purple_shulker_box
execute in pubb:arena run execute if entity @s[tag=lt_rich] run setblock ~ ~ ~ minecraft:orange_shulker_box
execute if entity @s[tag=lt_poor] run data merge block ~ ~ ~ {CustomName:{text:"RARE | 稀有",color:"#55FFFF",bold:true},LootTable:"pubb:draw/rare"}
execute if entity @s[tag=lt_medium] run data merge block ~ ~ ~ {CustomName:{text:"EPIC | 史诗",color:"#C86BFF",bold:true},LootTable:"pubb:draw/epic"}
execute if entity @s[tag=lt_rich] run data merge block ~ ~ ~ {CustomName:{text:"LEGENDARY | 传说",color:"#FFAA00",bold:true},LootTable:"pubb:draw/legendary"}
