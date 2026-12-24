# 管理员命令：选择 random（发车时随机抽取 to_death / to_top），并开启 60 秒聊天报名。
function fbo:load
execute if score #state fbo_state matches 1 run tellraw @a {"text":"[FBO] 已有一局在进行中。","color":"red"}
execute if score #state fbo_state matches 1 run return 0
execute if score #state fbo_state matches 2 run tellraw @a [{"text":"[FBO] ","color":"aqua","bold":true},{"text":"报名已在进行中，剩余 ","color":"yellow"},{"score":{"name":"#signup","objective":"fbo_tmp"},"color":"gold"},{"text":" 秒。请等待倒计时结束。","color":"yellow"}]
execute if score #state fbo_state matches 2 run return 0
scoreboard players set mode fbo_cfg 2
function fbo:lobby/signup_start
