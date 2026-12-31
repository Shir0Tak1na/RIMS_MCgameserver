# 立即发车受理：对局/结算中（1..5）拒绝；报名中（6）允许直接发车
function swon:plan/conflict
execute if score plan_reject rims_plan matches 1 run return 0
execute if score #state swon_state matches 1..5 run tellraw @s {"text":"[天弃之子] 当前已有一局正在运行。","color":"red"}
execute if score #state swon_state matches 1..5 run scoreboard players set plan_reject rims_plan 1
execute if score plan_reject rims_plan matches 1 run return 0
# 场地是否需要重建：没就绪 / 脏标记 / 版本不符（地形不是回滚的，版本变了必须重建）
scoreboard players set #need_build swon_tmp 0
execute unless score #map_ready swon_map matches 1 run scoreboard players set #need_build swon_tmp 1
execute if score #map_dirty swon_map matches 1 run scoreboard players set #need_build swon_tmp 1
execute unless score #map_ver swon_map matches 3 run scoreboard players set #need_build swon_tmp 1
# 场地现成：直接告诉计划管理器可以入场（不浪费 20 秒重铺）
execute if score #need_build swon_tmp matches 0 run function rims:plan/ready
# 需要重建时不再另起 swon:phase 建图黄条：顶部只由 rims:lobby 显示“场地准备中”，建好后入场由 game/start 重建本玩法对局条
execute if score #need_build swon_tmp matches 1 run tellraw @a {"text":"[天弃之子] 正在生成场地图（约 20 秒），建好后自动发车。","color":"yellow"}
