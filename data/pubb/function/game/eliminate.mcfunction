# 单个玩家被淘汰：记录死亡位置 → 转旁观 → 摘存活标记 → 报剩余人数
# deathCount 先归零，避免同一次死亡重复结算
scoreboard players set @s rims_death 0
scoreboard players set @s rims_death_last 0
tag @s remove alive
attribute @s minecraft:scale modifier remove rims:mushroom_scale
scoreboard players set @s mushroom_expire 0
tag @s add eliminated
tag @s remove skydiving
# 观战优化：doImmediateRespawn 让死亡后原地复活，这里立刻切成旁观，并把重生点钉在死亡处
execute store result storage pubb:respawn x double 1 run data get entity @s Pos[0]
execute store result storage pubb:respawn y double 1 run data get entity @s Pos[1]
execute store result storage pubb:respawn z double 1 run data get entity @s Pos[2]
function pubb:game/spawnpoint_here with storage pubb:respawn
gamemode spectator @s
scoreboard players set alive rims_game 0
execute in pubb:arena run execute as @a[tag=alive] run scoreboard players add alive rims_game 1
title @s subtitle {"text":"你被淘汰了，已切换到旁观视角","color":"gray"}
title @s title {"text":"ELIMINATED","color":"red","bold":true}
# 只剩最后一人时给全场一个提示
execute if score alive rims_game matches 1 run tellraw @a {"text":"[RIMS] 只剩最后 1 人，满足条件后结算。","color":"gold"}
