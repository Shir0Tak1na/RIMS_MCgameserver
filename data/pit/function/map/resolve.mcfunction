# 天坑地图接口：建场前把配置 map（pit_cfg）解析为已注册地图编号（#map pit_tmp）。
# 只由 session/begin 调用。默认 #min_y=-11、#max_y=79（被活动地图 meta 覆盖），
# 校验后把 min_y / dy 写入 storage pit:map active，供热路径 check_bounds 宏读取。
function pit:load
scoreboard players add map pit_cfg 0
execute unless score map pit_cfg matches 1..999 run tellraw @a [{"text":"[天坑] 地图编号无效（有效 1..999），已改为地图 1（经典天坑）。","color":"red"}]
execute unless score map pit_cfg matches 1..999 run scoreboard players set map pit_cfg 1
scoreboard players operation #map pit_tmp = map pit_cfg
scoreboard players set #map_ok pit_tmp 0
# 默认范围也是防呆：模板未设置 min_y/max_y 时仍能得到一个可用的活动玩家范围。
scoreboard players set #min_y pit_tmp -11
scoreboard players set #max_y pit_tmp 79
function #pit:map/meta
execute if score #map_ok pit_tmp matches 0 run tellraw @a [{"text":"[天坑] 地图编号 ","color":"red"},{"score":{"name":"#map","objective":"pit_tmp"},"color":"yellow"},{"text":" 未注册或未启用，已回退到地图 1（经典天坑）。","color":"red"}]
execute if score #map_ok pit_tmp matches 0 run scoreboard players set map pit_cfg 1
execute if score #map_ok pit_tmp matches 0 run scoreboard players set #map pit_tmp 1
execute if score #map_ok pit_tmp matches 0 run scoreboard players set #min_y pit_tmp -11
execute if score #map_ok pit_tmp matches 0 run scoreboard players set #max_y pit_tmp 79
# 本次调用的 #map_ok 仍是 0，所以会额外触发地图 1 的 meta；若地图 1 也缺失则后续 build 会报告失败。
execute if score #map_ok pit_tmp matches 0 run function #pit:map/meta
# 活动玩家高度范围必须落在维度世界高度 -64..319 内且跨度合法，否则退回默认范围。
execute unless score #min_y pit_tmp matches -64..319 run scoreboard players set #min_y pit_tmp -11
execute unless score #max_y pit_tmp matches -64..319 run scoreboard players set #max_y pit_tmp 79
scoreboard players operation #dy pit_tmp = #max_y pit_tmp
scoreboard players operation #dy pit_tmp -= #min_y pit_tmp
execute unless score #dy pit_tmp matches 1..383 run tellraw @a [{"text":"[天坑] 地图编号 ","color":"red"},{"score":{"name":"#map","objective":"pit_tmp"},"color":"yellow"},{"text":" 的 min_y/max_y 范围非法，已改用默认范围 -11..79。","color":"red"}]
execute unless score #dy pit_tmp matches 1..383 run scoreboard players set #min_y pit_tmp -11
execute unless score #dy pit_tmp matches 1..383 run scoreboard players set #max_y pit_tmp 79
scoreboard players operation #dy pit_tmp = #max_y pit_tmp
scoreboard players operation #dy pit_tmp -= #min_y pit_tmp
execute store result storage pit:map active.min_y int 1 run scoreboard players get #min_y pit_tmp
execute store result storage pit:map active.dy int 1 run scoreboard players get #dy pit_tmp
