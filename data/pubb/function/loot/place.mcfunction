# 单个点位：先按配置阈值（默认 6:3:1）抽起始档；该档决定盒色、名称与起抽类别权重。
# 箱内每次抽取独立以 10% 从下一档的同类别池抽取；仅 rare 起抽升到 epic 后，同一次还可再以 10% 升到 legendary。
# 不对整箱做一次性升档；起始档的旧标签名 lt_poor/lt_medium/lt_rich 沿用。pubb:poor/medium/rich 仅作为旧外部接口保留。
# 落位格必须还是「能被箱子占掉」的：空气/水/花草等。若被别的流程换成了实心块，
#   就不硬放（否则会把墙/地板挖出一个箱子），交给 10 秒后的 ensure 兜底。
execute unless block ~ ~ ~ #minecraft:replaceable run return 0
execute if block ~ ~ ~ minecraft:lava run return 0
tag @s remove lt_poor
tag @s remove lt_medium
tag @s remove lt_rich
execute store result score loot_r safe_zone run random value 1..100

# 起始档（仍由 pubb:cfg 可调）
execute if score loot_r safe_zone <= cfg_tier1 rims_cfg run tag @s add lt_poor
execute if score loot_r safe_zone > cfg_tier1 rims_cfg if score loot_r safe_zone <= cfg_tier2 rims_cfg run tag @s add lt_medium
execute if score loot_r safe_zone > cfg_tier2 rims_cfg run tag @s add lt_rich

# 1) 起始档的容器（盒色/名称只表示起始档，最终产出以箱内物品提示为准）
execute in pubb:arena run execute if entity @s[tag=lt_poor] run setblock ~ ~ ~ minecraft:light_blue_shulker_box
execute in pubb:arena run execute if entity @s[tag=lt_medium] run setblock ~ ~ ~ minecraft:purple_shulker_box
execute in pubb:arena run execute if entity @s[tag=lt_rich] run setblock ~ ~ ~ minecraft:orange_shulker_box
execute if entity @s[tag=lt_poor] run data merge block ~ ~ ~ {CustomName:{text:"RARE | 稀有",color:"#55FFFF",bold:true},LootTable:"pubb:draw/rare"}
execute if entity @s[tag=lt_medium] run data merge block ~ ~ ~ {CustomName:{text:"EPIC | 史诗",color:"#C86BFF",bold:true},LootTable:"pubb:draw/epic"}
execute if entity @s[tag=lt_rich] run data merge block ~ ~ ~ {CustomName:{text:"LEGENDARY | 传说",color:"#FFAA00",bold:true},LootTable:"pubb:draw/legendary"}

# 2) 装饰下落块早已移除：落在半砖/不完整方块上会变成掉落物；实际箱子只由上面的 setblock 放置
