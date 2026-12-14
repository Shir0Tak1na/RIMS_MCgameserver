# 单个点位：按 6:3:1 档位直接 setblock 放潜影盒（poor/medium/rich）
#   poor = 浅蓝（rare）/ medium = 紫（epic）/ rich = 橙（legendary）；红留给空投
# 发光标记不在这里生成：改由 pubb:loot/glow_all 在准备期开始时统一点亮
# 落位格必须还是「能被箱子占掉」的：空气/水/花草等。若被别的流程换成了实心块，
#   就不硬放（否则会把墙/地板挖出一个箱子），交给 10 秒后的 ensure 兜底。
execute unless block ~ ~ ~ #minecraft:replaceable run return 0
execute if block ~ ~ ~ minecraft:lava run return 0
execute store result score loot_r safe_zone run random value 1..100

# 品质标签：准备期点灯时按标签决定颜色
execute if score loot_r safe_zone <= cfg_tier1 rims_cfg run tag @s add lt_poor
execute if score loot_r safe_zone > cfg_tier1 rims_cfg if score loot_r safe_zone <= cfg_tier2 rims_cfg run tag @s add lt_medium
execute if score loot_r safe_zone > cfg_tier2 rims_cfg run tag @s add lt_rich

# 1) 真容器
execute in pubb:arena run execute if score loot_r safe_zone <= cfg_tier1 rims_cfg run setblock ~ ~ ~ minecraft:light_blue_shulker_box
execute in pubb:arena run execute if score loot_r safe_zone > cfg_tier1 rims_cfg if score loot_r safe_zone <= cfg_tier2 rims_cfg run setblock ~ ~ ~ minecraft:purple_shulker_box
execute in pubb:arena run execute if score loot_r safe_zone > cfg_tier2 rims_cfg run setblock ~ ~ ~ minecraft:orange_shulker_box
execute if score loot_r safe_zone <= cfg_tier1 rims_cfg run data merge block ~ ~ ~ {CustomName:{text:"Rare",color:"aqua",bold:true},LootTable:"pubb:poor"}
execute if score loot_r safe_zone > cfg_tier1 rims_cfg if score loot_r safe_zone <= cfg_tier2 rims_cfg run data merge block ~ ~ ~ {CustomName:{text:"Epic",color:"light_purple",bold:true},LootTable:"pubb:medium"}
execute if score loot_r safe_zone > cfg_tier2 rims_cfg run data merge block ~ ~ ~ {CustomName:{text:"Legendary",color:"gold",bold:true},LootTable:"pubb:rich"}

# 2) 装饰下落块早已移除：落在半砖/不完整方块上会变成掉落物；实际箱子只由上面的 setblock 放置
