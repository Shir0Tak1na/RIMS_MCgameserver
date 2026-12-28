# 初始化 PUBB 状态侧栏计分板与颜色队伍。
# 空闲时（state=0）绝不强制霸屏显示 sidebar；仅当 PUBB 进行中（1..7）才经 rims:ui 申请显示。
# 先在提前返回保护之前幂等释放非运行态残留的 pubb 栈项（按 owner 精确移除，不影响运行中的小游戏）。
execute unless score state rims_game matches 1..7 run function pubb:hud/release
execute if score state br_state matches 1.. run return 0
execute if score state cp_state matches 1.. run return 0
# 天弃之子用自己的 swon_hud 侧栏：对局/报名中 reload 也不能把它顶掉
execute if score #state swon_state matches 1.. run return 0
# FBO to_top 模式用自己的 fbo_score 侧栏：对局中 reload 也不能把它顶掉
execute if score #state fbo_state matches 1 if score #mode fbo_tmp matches 1 run return 0
# 侧边栏状态面板（只初始化计分板与队伍，不无条件 setdisplay）
# 名字不带引号：带引号会把引号本身存进名字里（实测）
scoreboard objectives remove rims_hud
scoreboard objectives add rims_hud dummy "R.I.M.S."

scoreboard players set #hud_src rims_game 0
scoreboard players set #20 rims_game 20

scoreboard players set 阶段 rims_hud 0
scoreboard players set 剩余 rims_hud 0
scoreboard players set 存活 rims_hud 0
scoreboard players set 边界 rims_hud 0

# 队伍只用来决定这一行的颜色
team remove hud_phase
team remove hud_time
team remove hud_alive
team remove hud_border
team add hud_phase
team add hud_time
team add hud_alive
team add hud_border
team modify hud_phase color gray
team modify hud_time color yellow
team modify hud_alive color green
team modify hud_border color aqua
team join hud_phase 阶段
team join hud_time 剩余
team join hud_alive 存活
team join hud_border 边界

# 仅在 PUBB 运行中才申请显示侧栏（空闲释放已在顶部提前返回保护前执行）
execute if score state rims_game matches 1..7 run function pubb:hud/acquire
