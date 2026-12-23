# 报名与准备（设计案 一局流程 1）：主世界等待区报名，倒计时结束自动发车
# 交给通用开场计划管理器（rims:plan）：受理 = 拉回等待区 / 清包 / 切冒险 / state 6；
# 备场 = arena/build；倒计时 = 报名时钟；入场 = swon:lobby/finish。
# 与 swon:start 的区别：lobby 有倒计时和人数检查；start 是房主立即发车。
scoreboard players set req_game rims_plan 4
scoreboard players set req_mode rims_plan 1
scoreboard players set req_parallel rims_plan 1
scoreboard players set req_ticks rims_plan 1200
scoreboard players set req_hold_max rims_plan 0
scoreboard players set req_force rims_plan 0
function rims:plan/open
