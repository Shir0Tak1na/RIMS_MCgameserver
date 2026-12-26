# 报名与准备（设计案 一局流程 1）：玩家用 /function swon:join 写入统一报名（rims:signup, game=4），倒计时结束自动发车
# 交给通用开场计划管理器（rims:plan）：受理 = state 6 + 报名大厅界面（不再拉人/清包）；统一由 rims:signup 播报倒计时；
# 备场 = arena/build；倒计时 = 报名时钟；入场 = swon:lobby/finish。
# 与 swon:start 的区别：lobby 有倒计时和人数检查；start 是房主立即发车。
scoreboard players set req_game rims_plan 4
scoreboard players set req_mode rims_plan 1
scoreboard players set req_parallel rims_plan 1
scoreboard players set req_ticks rims_plan 1200
scoreboard players set req_hold_max rims_plan 0
scoreboard players set req_force rims_plan 0
function rims:plan/open
