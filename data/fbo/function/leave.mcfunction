# 退出报名/候场（仅空闲或报名阶段；对局/清场中请等结算或由管理员中止）。
# 只退出 FBO 这一边的报名，不清其他玩法的报名或参赛身份。
function fbo:load
execute unless entity @s[type=minecraft:player] run return 0
execute if score #state fbo_state matches 1 run tellraw @s {"text":"[FBO] 对局进行中，暂时不能退出候场。","color":"red"}
execute if score #state fbo_state matches 1 run return 0
execute if score #state fbo_state matches 3 run tellraw @s {"text":"[FBO] 竞技场正在清理备场中，暂时不能退出候场。","color":"red"}
execute if score #state fbo_state matches 3 run return 0
function fbo:signup/limits
function rims:signup/leave_game
