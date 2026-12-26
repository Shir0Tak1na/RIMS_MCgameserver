# 调试直达：请求 to_death 模式，由调用者经 rims:plan 发起调试局（受理成功后再写入 mode fbo_cfg）。
function fbo:load
execute if score #state fbo_state matches 1 run tellraw @s {"text":"[FBO] 已有一局在进行中。","color":"red"}
execute if score #state fbo_state matches 1 run return 0
execute if score #state fbo_state matches 2 run tellraw @s {"text":"[FBO] 报名进行中，请等待发车或先用 /function fbo:stop 取消报名。","color":"red"}
execute if score #state fbo_state matches 2 run return 0
execute if score #state fbo_state matches 3 run tellraw @s {"text":"[FBO] 竞技场正在清理备场中，请稍候。","color":"red"}
execute if score #state fbo_state matches 3 run return 0
scoreboard players set #req_mode fbo_tmp 0
function fbo:ministerstart/open
