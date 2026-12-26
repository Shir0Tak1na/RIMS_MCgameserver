# 加入报名/候场。任意维度均可（含正在天坑对局中的玩家）；对局中不接收新玩家。
# 报名名单、人数上下限、满员与重复报名判断统一由 rims:signup/join_player 负责；发车时才把在线报名者转为参赛者。
function fbo:load
execute unless entity @s[type=minecraft:player] run return 0
execute if score #state fbo_state matches 1 run tellraw @s {"text":"[FBO] 对局进行中，请等本局结束后再加入。","color":"red"}
execute if score #state fbo_state matches 1 run return 0
execute if score #state fbo_state matches 3 run tellraw @s {"text":"[FBO] 竞技场正在清理备场中，请稍候。","color":"red"}
execute if score #state fbo_state matches 3 run return 0
function fbo:signup/limits
function rims:signup/join_player
