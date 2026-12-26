# 只在缺失时写入默认值，/reload 不覆盖服主调参
execute unless score target_goals br_cfg matches 0.. run scoreboard players set target_goals br_cfg 5
execute unless score time_limit br_cfg matches 0.. run scoreboard players set time_limit br_cfg 600
execute unless score respawn_delay br_cfg matches 1.. run scoreboard players set respawn_delay br_cfg 60
execute unless score restore_goal br_cfg matches 0.. run scoreboard players set restore_goal br_cfg 1
# 补箭阶梯：满额 arrow_max 时 arrow_base（15 秒），每离目标差 1 支减少 arrow_step（2 秒），最低 arrow_min
execute unless score arrow_max br_cfg matches 1.. run scoreboard players set arrow_max br_cfg 3
execute unless score arrow_base br_cfg matches 1.. run scoreboard players set arrow_base br_cfg 300
execute unless score arrow_step br_cfg matches 0.. run scoreboard players set arrow_step br_cfg 40
execute unless score arrow_min br_cfg matches 1.. run scoreboard players set arrow_min br_cfg 20
execute unless score dc_grace br_cfg matches 1.. run scoreboard players set dc_grace br_cfg 200
execute if score target_goals br_cfg matches 0 if score time_limit br_cfg matches 0 run scoreboard players set target_goals br_cfg 5
# 开局人数门槛：默认 2；调成 1 就允许单人开局（单人练习不必再用 start/test）
execute unless score min_players br_cfg matches 1.. run scoreboard players set min_players br_cfg 2
# 报名人数上限（默认 100，名单满后 join 会拒绝）
execute unless score max_players br_cfg matches 1.. run scoreboard players set max_players br_cfg 100
# 1 = 分队后再拉平到 |红-蓝| <= 1；0 = 允许两队人数不等（手动 3v2 也原样保留）
execute unless score auto_balance br_cfg matches 0.. run scoreboard players set auto_balance br_cfg 1
# 1 = 中途加入自动补进人少的一队；0 = 中途加入进观战（旧行为）
execute unless score late_join br_cfg matches 0.. run scoreboard players set late_join br_cfg 0
# 大厅等待（秒）：对齐 PUBB 的 /function pubb:start 开局——先在大厅等倒计时，结束后入场
execute unless score lobby_time br_cfg matches 1.. run scoreboard players set lobby_time br_cfg 60
