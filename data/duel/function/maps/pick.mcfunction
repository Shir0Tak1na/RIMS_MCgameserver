# 根据 #map_pool duel_tmp（1=arena 共用池，2=sumo 专用池）或 map duel_cfg 指定值选定本局 #map duel_tmp。
# 池内地图 >= 2 张时，若随机命中上一局地图则自动顺移一位，避免连续重复。
function duel:maps/pools
data modify storage duel:data map_name set value "自定义地图"
# 若管理员通过 scoreboard players set map duel_cfg <编号> 指定了固定地图，直接使用
execute if score map duel_cfg matches 1.. run scoreboard players operation #map duel_tmp = map duel_cfg
execute if score map duel_cfg matches 1.. run return 1

# 复制对应地图池到 active_pool，并读取上一次该池抽到的地图编号
data modify storage duel:maps active_pool set from storage duel:maps pool_arena
scoreboard players operation #prev_map duel_tmp = #last_map_p1 duel_tmp
execute if score #map_pool duel_tmp matches 2 run data modify storage duel:maps active_pool set from storage duel:maps pool_sumo
execute if score #map_pool duel_tmp matches 2 run scoreboard players operation #prev_map duel_tmp = #last_map_p2 duel_tmp

execute store result score #pool_len duel_tmp run data get storage duel:maps active_pool
# 兜底：若池为空，回退默认基础图
execute unless score #pool_len duel_tmp matches 1.. run scoreboard players set #map duel_tmp 1
execute unless score #pool_len duel_tmp matches 1.. if score #map_pool duel_tmp matches 2 run scoreboard players set #map duel_tmp 2
execute unless score #pool_len duel_tmp matches 1.. run return 0

# 计算 max_idx = pool_len - 1，随机抽取 0..max_idx
scoreboard players set #pick_idx duel_tmp 0
scoreboard players operation #max_idx duel_tmp = #pool_len duel_tmp
scoreboard players remove #max_idx duel_tmp 1
execute if score #max_idx duel_tmp matches 1.. store result storage duel:maps args.max_idx int 1 run scoreboard players get #max_idx duel_tmp
execute if score #max_idx duel_tmp matches 1.. run function duel:maps/roll_idx with storage duel:maps args

# 取出候选地图 id；若池内 >= 2 张且与上一局相同，则顺移下一张 (idx + 1) % pool_len
execute store result storage duel:maps args.idx int 1 run scoreboard players get #pick_idx duel_tmp
function duel:maps/get_at with storage duel:maps args
execute store result score #map duel_tmp run data get storage duel:maps picked.id 1

execute if score #pool_len duel_tmp matches 2.. if score #map duel_tmp = #prev_map duel_tmp run scoreboard players add #pick_idx duel_tmp 1
execute if score #pool_len duel_tmp matches 2.. if score #map duel_tmp = #prev_map duel_tmp run scoreboard players operation #pick_idx duel_tmp %= #pool_len duel_tmp
execute if score #pool_len duel_tmp matches 2.. if score #map duel_tmp = #prev_map duel_tmp store result storage duel:maps args.idx int 1 run scoreboard players get #pick_idx duel_tmp
execute if score #pool_len duel_tmp matches 2.. if score #map duel_tmp = #prev_map duel_tmp run function duel:maps/get_at with storage duel:maps args
execute if score #pool_len duel_tmp matches 2.. if score #map duel_tmp = #prev_map duel_tmp store result score #map duel_tmp run data get storage duel:maps picked.id 1

# 记录本池上一局地图与地图显示名
execute if score #map_pool duel_tmp matches 1 run scoreboard players operation #last_map_p1 duel_tmp = #map duel_tmp
execute if score #map_pool duel_tmp matches 2 run scoreboard players operation #last_map_p2 duel_tmp = #map duel_tmp
execute if data storage duel:maps picked.name run data modify storage duel:data map_name set from storage duel:maps picked.name
return 1
