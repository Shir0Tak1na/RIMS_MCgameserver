# 报名倒计时：由通用计划管理器逐 tick 调用（plan_timer 是唯一时钟）
# 镜像到 #lobby_timer / #lobby_sec，旧 status / probe 的读数保持不变
execute unless score plan_phase rims_plan matches 3 run return 0
scoreboard players operation #lobby_timer swon_tmp = plan_timer rims_plan
scoreboard players operation #lobby_sec swon_tmp = plan_timer rims_plan
scoreboard players operation #lobby_sec swon_tmp /= #20 swon_tmp
# 报名人数/播报全部走统一 rims:signup（pending、game=4）
function swon:signup/limits
function rims:signup/count
scoreboard players operation #lobby_n swon_tmp = #pending rims_signup
# 统一整秒播报（50/40/30/20/10/5..1 秒，含报名/退出按钮）
function rims:signup/tick
scoreboard players add #lobby_clock swon_tmp 1
execute if score #lobby_clock swon_tmp matches 20.. run scoreboard players set #lobby_clock swon_tmp 0
execute if score #lobby_clock swon_tmp matches 0 if score #map_ready swon_map matches 1 run title @a actionbar [{"text":"报名中 · 剩余 ","color":"gold"},{"score":{"name":"#lobby_sec","objective":"swon_tmp"},"color":"yellow"},{"text":" 秒 · 已报名 ","color":"gold"},{"score":{"name":"#lobby_n","objective":"swon_tmp"},"color":"aqua"},{"text":" 人","color":"gold"}]
execute if score #lobby_clock swon_tmp matches 0 if score #map_ready swon_map matches 0 run title @a actionbar [{"text":"正在生成场地图 · 已报名 ","color":"yellow"},{"score":{"name":"#lobby_n","objective":"swon_tmp"},"color":"aqua"},{"text":" 人","color":"yellow"}]
