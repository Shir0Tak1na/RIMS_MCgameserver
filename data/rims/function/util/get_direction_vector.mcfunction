# 读取 @s 的视线方向向量（单位长度，存 generic:data output.direction_vector）
# 修复潜行时方向错：不再用玩家 NBT Pos 去减一个按局部坐标锚点取的点。
# 原写法把「玩家脚底」和「按执行锚点向前 1 格」混算；潜行/爬行后视高改变、
# 或调用链带着别的锚点进来时，y 会混入视高差。这里改为同一锚点取两点：
# 眼睛位置（^ ^ ^0）→ 眼睛前方 1 格（^ ^ ^1），两点相减就只剩纯视线向量，
# 完全不用 Pos，也不受潜行/爬行/缩放改变视高的影响。
scoreboard objectives add var dummy Var

# 清掉可能残留的采样点（只在当前维度、@s 所在处执行）
execute at @s run kill @e[type=minecraft:marker,tag=rims_dir_from]
execute at @s run kill @e[type=minecraft:marker,tag=rims_dir_to]
execute at @s anchored eyes positioned ^ ^ ^0 run summon marker ~ ~ ~ {Tags:["rims_dir_from"]}
execute at @s anchored eyes positioned ^ ^ ^1 run summon marker ~ ~ ~ {Tags:["rims_dir_to"]}

execute as @e[type=minecraft:marker,tag=rims_dir_from,limit=1] store result score x1 var run data get entity @s Pos[0] 1000
execute as @e[type=minecraft:marker,tag=rims_dir_from,limit=1] store result score y1 var run data get entity @s Pos[1] 1000
execute as @e[type=minecraft:marker,tag=rims_dir_from,limit=1] store result score z1 var run data get entity @s Pos[2] 1000
execute as @e[type=minecraft:marker,tag=rims_dir_to,limit=1] store result score x2 var run data get entity @s Pos[0] 1000
execute as @e[type=minecraft:marker,tag=rims_dir_to,limit=1] store result score y2 var run data get entity @s Pos[1] 1000
execute as @e[type=minecraft:marker,tag=rims_dir_to,limit=1] store result score z2 var run data get entity @s Pos[2] 1000
execute at @s run kill @e[type=minecraft:marker,tag=rims_dir_from]
execute at @s run kill @e[type=minecraft:marker,tag=rims_dir_to]

scoreboard players operation x2 var -= x1 var
scoreboard players operation y2 var -= y1 var
scoreboard players operation z2 var -= z1 var

data modify storage generic:data output.direction_vector set value [0d,0d,0d]
execute store result storage generic:data output.direction_vector[0] double 0.001 run scoreboard players get x2 var
execute store result storage generic:data output.direction_vector[1] double 0.001 run scoreboard players get y2 var
execute store result storage generic:data output.direction_vector[2] double 0.001 run scoreboard players get z2 var
