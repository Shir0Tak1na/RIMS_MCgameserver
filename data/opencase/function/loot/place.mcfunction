# 单个点位：按 6:3:1 档位直接 setblock 放潜影盒（poor/medium/rich）
#   poor = 浅蓝（rare）/ medium = 紫（epic）/ rich = 橙（legendary）；红留给空投
# 发光标记不在这里生成：改由 opencase:loot/glow_all 在准备期开始时统一点亮
execute store result score loot_r safe_zone run random value 1..100

# 品质标签：准备期点灯时按标签决定颜色
execute if score loot_r safe_zone <= cfg_tier1 rims_cfg run tag @s add lt_poor
execute if score loot_r safe_zone > cfg_tier1 rims_cfg if score loot_r safe_zone <= cfg_tier2 rims_cfg run tag @s add lt_medium
execute if score loot_r safe_zone > cfg_tier2 rims_cfg run tag @s add lt_rich

# 1) 真容器
execute if score loot_r safe_zone <= cfg_tier1 rims_cfg run setblock ~ ~ ~ minecraft:light_blue_shulker_box
execute if score loot_r safe_zone > cfg_tier1 rims_cfg if score loot_r safe_zone <= cfg_tier2 rims_cfg run setblock ~ ~ ~ minecraft:purple_shulker_box
execute if score loot_r safe_zone > cfg_tier2 rims_cfg run setblock ~ ~ ~ minecraft:orange_shulker_box
execute if score loot_r safe_zone <= cfg_tier1 rims_cfg run data merge block ~ ~ ~ {CustomName:{text:"Rare",color:"aqua",bold:true},LootTable:"opencase:poor"}
execute if score loot_r safe_zone > cfg_tier1 rims_cfg if score loot_r safe_zone <= cfg_tier2 rims_cfg run data merge block ~ ~ ~ {CustomName:{text:"Epic",color:"light_purple",bold:true},LootTable:"opencase:medium"}
execute if score loot_r safe_zone > cfg_tier2 rims_cfg run data merge block ~ ~ ~ {CustomName:{text:"Legendary",color:"gold",bold:true},LootTable:"opencase:rich"}

# 2) 装饰下落块已移除：落在半砖/不完整方块上会变成掉落物；实际箱子由上面的 setblock 放置



