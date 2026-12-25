# 注册默认侧栏（即使小游戏进行中提前 return，reload 后也能保持默认项可回退）
data modify storage rims:ui default_sidebar set value "rims_hud"
# 小游戏进行中不要抢侧边栏（reload 时也不要把 rims_hud 顶回去）
execute if score state br_state matches 1.. run return 0
execute if score state cp_state matches 1.. run return 0
# 天弃之子用自己的 swon_hud 侧栏：对局/报名中 reload 也不能把它顶掉
execute if score #state swon_state matches 1.. run return 0
# FBO to_top 模式用自己的 fbo_score 侧栏：对局中 reload 也不能把它顶掉
execute if score #state fbo_state matches 1 if score #mode fbo_tmp matches 1 run return 0
# 侧边栏状态面板
# 名字不带引号：带引号会把引号本身存进名字里（实测）
scoreboard objectives remove rims_hud
scoreboard objectives add rims_hud dummy "R.I.M.S."
scoreboard objectives setdisplay sidebar rims_hud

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

