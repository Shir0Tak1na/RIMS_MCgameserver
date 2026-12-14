# 兜底：这个点位没有容器时，按 6:3:1 档位直接放对应颜色的潜影盒
# 落位格必须还能被箱子占掉（空气/水/花草等）；实心块就放弃，别挖墙
execute unless block ~ ~ ~ #minecraft:replaceable run return 0
execute if block ~ ~ ~ minecraft:lava run return 0
tag @s remove lt_poor
tag @s remove lt_medium
tag @s remove lt_rich
execute store result score loot_r safe_zone run random value 1..100
execute if score loot_r safe_zone <= cfg_tier1 rims_cfg run tag @s add lt_poor
execute if score loot_r safe_zone > cfg_tier1 rims_cfg if score loot_r safe_zone <= cfg_tier2 rims_cfg run tag @s add lt_medium
execute if score loot_r safe_zone > cfg_tier2 rims_cfg run tag @s add lt_rich
execute in pubb:arena run execute if score loot_r safe_zone <= cfg_tier1 rims_cfg run setblock ~ ~ ~ minecraft:light_blue_shulker_box
execute in pubb:arena run execute if score loot_r safe_zone > cfg_tier1 rims_cfg if score loot_r safe_zone <= cfg_tier2 rims_cfg run setblock ~ ~ ~ minecraft:purple_shulker_box
execute in pubb:arena run execute if score loot_r safe_zone > cfg_tier2 rims_cfg run setblock ~ ~ ~ minecraft:orange_shulker_box
execute if score loot_r safe_zone <= cfg_tier1 rims_cfg run data merge block ~ ~ ~ {CustomName:{text:"Rare",color:"light_blue",bold:true},LootTable:"pubb:poor"}
execute if score loot_r safe_zone > cfg_tier1 rims_cfg if score loot_r safe_zone <= cfg_tier2 rims_cfg run data merge block ~ ~ ~ {CustomName:{text:"Epic",color:"purple",bold:true},LootTable:"pubb:medium"}
execute if score loot_r safe_zone > cfg_tier2 rims_cfg run data merge block ~ ~ ~ {CustomName:{text:"Legendary",color:"orange",bold:true},LootTable:"pubb:rich"}
