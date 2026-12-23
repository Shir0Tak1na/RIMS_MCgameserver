# 开始战桥：交给通用开场计划管理器（rims:plan）
#   受理 = start_impl（人数门槛 / 分队 / prepare）
#   备场 = 建桥（bridge:game/start_build 完成后调 rims:plan/ready）
#   倒计时 = 大厅等待（lobby_time 秒，默认 60，布局对齐 PUBB 的 60 秒大厅）
#   入场 = bridge:game/go
scoreboard players set req_game rims_plan 2
scoreboard players set req_mode rims_plan 1
scoreboard players set req_parallel rims_plan 0
scoreboard players operation req_ticks rims_plan = lobby_time br_cfg
scoreboard players operation req_ticks rims_plan *= #20 br_tmp
scoreboard players set req_hold_max rims_plan 400
scoreboard players set req_force rims_plan 0
function rims:plan/open
