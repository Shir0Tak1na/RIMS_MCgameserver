# 报名倒计时：由通用计划管理器逐 tick 调用（plan_timer 是唯一时钟）
# 镜像到 #lobby_timer / #lobby_sec，旧 status / probe / lobby_bar 的读数保持不变
execute unless score plan_phase rims_plan matches 3 run return 0
scoreboard players operation #lobby_timer swon_tmp = plan_timer rims_plan
scoreboard players operation #lobby_sec swon_tmp = plan_timer rims_plan
scoreboard players operation #lobby_sec swon_tmp /= #20 swon_tmp
scoreboard players set #lobby_n swon_tmp 0
execute as @a[tag=swon_participant] at @s if dimension minecraft:overworld run scoreboard players add #lobby_n swon_tmp 1
# 每秒刷大厅进度条（不依赖 game/tick 的状态分发）
function swon:ui/lobby_bar
scoreboard players add #lobby_clock swon_tmp 1
execute if score #lobby_clock swon_tmp matches 20.. run scoreboard players set #lobby_clock swon_tmp 0
execute if score #lobby_clock swon_tmp matches 0 if score #map_ready swon_map matches 1 run title @a actionbar [{"text":"报名中 · 剩余 ","color":"gold"},{"score":{"name":"#lobby_sec","objective":"swon_tmp"},"color":"yellow"},{"text":" 秒 · 已报名 ","color":"gold"},{"score":{"name":"#lobby_n","objective":"swon_tmp"},"color":"aqua"},{"text":" 人","color":"gold"}]
execute if score #lobby_clock swon_tmp matches 0 if score #map_ready swon_map matches 0 run title @a actionbar [{"text":"正在生成场地图 · 已报名 ","color":"yellow"},{"score":{"name":"#lobby_n","objective":"swon_tmp"},"color":"aqua"},{"text":" 人","color":"yellow"}]
# 发车前的秒级提示：只在场地就绪时弹，和真正的发车时刻对齐
execute if score plan_timer rims_plan matches 600 if score #map_ready swon_map matches 1 run tellraw @a {"text":"[天弃之子] 10 秒后发车。","color":"yellow"}
execute if score plan_timer rims_plan matches 60 if score #map_ready swon_map matches 1 run title @a actionbar {"text":"3","color":"gold","bold":true}
execute if score plan_timer rims_plan matches 40 if score #map_ready swon_map matches 1 run title @a actionbar {"text":"2","color":"gold","bold":true}
execute if score plan_timer rims_plan matches 20 if score #map_ready swon_map matches 1 run title @a actionbar {"text":"1","color":"gold","bold":true}
