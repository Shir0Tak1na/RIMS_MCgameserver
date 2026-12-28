# 管理员命令：选择 random（发车时随机抽取 to_death / to_top），并经 rims:plan 开启 60 秒聊天报名。
function fbo:load
execute if score #state fbo_state matches 1 run tellraw @a {"text":"[FBO] 已有一局在进行中。","color":"red"}
execute if score #state fbo_state matches 1 run return 0
execute if score #state fbo_state matches 2 run tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"报名已在进行中，剩余 ","color":"yellow"},{"score":{"name":"#signup","objective":"fbo_tmp"},"color":"gold"},{"text":" 秒。请等待倒计时结束。","color":"yellow"}]
execute if score #state fbo_state matches 2 run return 0
execute if score #state fbo_state matches 3 run tellraw @s {"text":"[FBO] 竞技场正在清理备场中，请稍候。","color":"red"}
execute if score #state fbo_state matches 3 run return 0
scoreboard players set #req_mode fbo_tmp 2
scoreboard players set req_game rims_plan 5
scoreboard players set req_mode rims_plan 1
scoreboard players set req_parallel rims_plan 1
scoreboard players set req_ticks rims_plan 1200
scoreboard players set req_hold_max rims_plan 0
scoreboard players set req_force rims_plan 0
function rims:plan/open
scoreboard players set #req_mode fbo_tmp -1
