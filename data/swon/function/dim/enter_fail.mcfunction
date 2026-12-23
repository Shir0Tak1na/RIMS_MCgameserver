# 入场失败：人没进到场地里（落点没有可站立地形，或落点区块没加载导致 tp 失败）
# 一律先送回主世界等待区，并把两种可能都说清楚，别让人以为自己没报名
execute in minecraft:overworld run tp @s -361 92 -307
execute in minecraft:overworld run spawnpoint @s -361 92 -307
tellraw @s [{"text":"[天弃之子] 入场失败：","color":"red"},{"text":"场地中心没有可站立地形，或落点区块没加载。已留在主世界；用 /function probe:swon 看「场地」那一行，或 /function swon:start 重试。","color":"gray"}]
